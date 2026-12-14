package com.dbu.opportunityseeker.security;

import com.dbu.opportunityseeker.domain.model.AuthToken;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.AuthTokenRepository;
import com.dbu.opportunityseeker.domain.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.time.Instant;
import java.util.Base64;
import java.util.HexFormat;
import java.util.Optional;

/**
 * Opaque sign-in tokens sent in the {@code X-Auth-Token} header.
 * They keep a user signed in when the browser does not keep the JSESSIONID cookie
 * (for example inside a cross-site iframe preview). Only the SHA-256 hash is stored.
 */
@Service
public class AuthTokenService {

    private static final Duration LIFETIME = Duration.ofDays(14);

    private final AuthTokenRepository tokenRepository;
    private final UserRepository userRepository;
    private final SecureRandom random = new SecureRandom();

    public AuthTokenService(AuthTokenRepository tokenRepository, UserRepository userRepository) {
        this.tokenRepository = tokenRepository;
        this.userRepository = userRepository;
    }

    @Transactional
    public String issue(User user) {
        byte[] bytes = new byte[32];
        random.nextBytes(bytes);
        String raw = Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);

        AuthToken token = new AuthToken();
        token.setUserId(user.getId());
        token.setTokenHash(hash(raw));
        token.setCreatedAt(Instant.now());
        token.setExpiresAt(Instant.now().plus(LIFETIME));
        tokenRepository.save(token);
        return raw;
    }

    @Transactional(readOnly = true)
    public Optional<UserPrincipal> authenticate(String rawToken) {
        if (rawToken == null || rawToken.isBlank()) {
            return Optional.empty();
        }
        return tokenRepository.findByTokenHash(hash(rawToken))
                .filter(token -> token.getExpiresAt().isAfter(Instant.now()))
                .flatMap(token -> userRepository.findById(token.getUserId()))
                .filter(User::isActive)
                .map(UserPrincipal::new);
    }

    @Transactional
    public void revoke(String rawToken) {
        if (rawToken != null && !rawToken.isBlank()) {
            tokenRepository.deleteByTokenHash(hash(rawToken));
        }
    }

    private String hash(String raw) {
        try {
            MessageDigest digest = MessageDigest.getInstance("SHA-256");
            return HexFormat.of().formatHex(digest.digest(raw.getBytes(StandardCharsets.UTF_8)));
        } catch (NoSuchAlgorithmException exception) {
            throw new IllegalStateException("SHA-256 is not available.", exception);
        }
    }
}
