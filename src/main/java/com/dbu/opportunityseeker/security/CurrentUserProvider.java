package com.dbu.opportunityseeker.security;

import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.UserRepository;
import com.dbu.opportunityseeker.error.ApiException;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;

import java.util.Optional;

@Component
public class CurrentUserProvider {

    private final UserRepository userRepository;

    public CurrentUserProvider(UserRepository userRepository) {
        this.userRepository = userRepository;
    }

    /** The signed-in user, or empty for a guest session. */
    public Optional<User> currentUser() {
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();
        if (authentication == null || !(authentication.getPrincipal() instanceof UserPrincipal principal)) {
            return Optional.empty();
        }
        return userRepository.findById(principal.getId());
    }

    public User requireUser() {
        return currentUser().orElseThrow(
                () -> new ApiException(HttpStatus.UNAUTHORIZED, "UNAUTHENTICATED", "Please sign in to continue."));
    }
}
