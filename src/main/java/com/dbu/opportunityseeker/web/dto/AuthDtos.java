package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.AccountType;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public final class AuthDtos {

    private AuthDtos() {
    }

    public record RegisterRequest(
            @NotBlank(message = "Email is required.")
            @Email(message = "Enter a valid email address.")
            @Size(max = 255, message = "Email is too long.")
            String email,

            @NotBlank(message = "Password is required.")
            @Size(min = 8, max = 72, message = "Use between 8 and 72 characters.")
            String password,

            @NotBlank(message = "Display name is required.")
            @Size(max = 120, message = "Display name is too long.")
            String displayName,

            @NotNull(message = "Choose an account type.")
            AccountType accountType) {
    }

    public record LoginRequest(
            @NotBlank(message = "Email is required.") String email,
            @NotBlank(message = "Password is required.") String password) {
    }

    public record SessionUser(
            Long id,
            String email,
            String displayName,
            AccountType accountType,
            boolean hasIndividualProfile,
            boolean hasOrganizationProfile,
            String authToken) {
    }

    public record CsrfToken(String headerName, String parameterName, String token) {
    }
}
