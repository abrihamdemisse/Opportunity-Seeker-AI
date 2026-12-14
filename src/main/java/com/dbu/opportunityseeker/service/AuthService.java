package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.AccountType;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.IndividualProfileRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationProfileRepository;
import com.dbu.opportunityseeker.domain.repository.UserRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.web.dto.AuthDtos;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final IndividualProfileRepository individualProfileRepository;
    private final OrganizationProfileRepository organizationProfileRepository;
    private final PasswordEncoder passwordEncoder;

    public AuthService(UserRepository userRepository,
                       IndividualProfileRepository individualProfileRepository,
                       OrganizationProfileRepository organizationProfileRepository,
                       PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.individualProfileRepository = individualProfileRepository;
        this.organizationProfileRepository = organizationProfileRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public User register(AuthDtos.RegisterRequest request) {
        String email = request.email().trim().toLowerCase(Locale.ROOT);
        if (userRepository.existsByEmailIgnoreCase(email)) {
            throw ApiException.conflict("An account with this email already exists.");
        }
        if (request.accountType() == AccountType.ADMIN) {
            throw ApiException.forbidden("Administrator accounts are created by an administrator.");
        }
        User user = new User();
        user.setEmail(email);
        user.setPasswordHash(passwordEncoder.encode(request.password()));
        user.setDisplayName(request.displayName().trim());
        user.setAccountType(request.accountType());
        user.setActive(true);
        return userRepository.save(user);
    }

    @Transactional(readOnly = true)
    public AuthDtos.SessionUser sessionUser(User user) {
        return sessionUser(user, null);
    }

    @Transactional(readOnly = true)
    public AuthDtos.SessionUser sessionUser(User user, String authToken) {
        boolean individual = individualProfileRepository.findByUserId(user.getId()).isPresent();
        boolean organization = organizationProfileRepository.findByUserId(user.getId()).isPresent();
        return new AuthDtos.SessionUser(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                user.getAccountType(),
                individual,
                organization,
                authToken);
    }

    @Transactional(readOnly = true)
    public User requireByEmail(String email) {
        return userRepository.findByEmailIgnoreCase(email.trim())
                .orElseThrow(() -> ApiException.notFound("This account does not exist."));
    }
}
