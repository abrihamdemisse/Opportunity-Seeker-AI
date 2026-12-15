package com.dbu.opportunityseeker.web;

import com.dbu.opportunityseeker.domain.enums.AccountType;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.security.CurrentUserProvider;
import com.dbu.opportunityseeker.service.OrganizationProfileService;
import com.dbu.opportunityseeker.service.ProfileService;
import com.dbu.opportunityseeker.web.dto.OrganizationDtos;
import com.dbu.opportunityseeker.web.dto.ProfileDtos;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api")
public class ProfileController {

    private final ProfileService profileService;
    private final OrganizationProfileService organizationProfileService;
    private final CurrentUserProvider currentUserProvider;

    public ProfileController(ProfileService profileService,
                             OrganizationProfileService organizationProfileService,
                             CurrentUserProvider currentUserProvider) {
        this.profileService = profileService;
        this.organizationProfileService = organizationProfileService;
        this.currentUserProvider = currentUserProvider;
    }

    @GetMapping("/profile")
    public ProfileDtos.ProfileResponse getProfile() {
        return profileService.getProfile(requireIndividual());
    }

    @PutMapping("/profile")
    public ProfileDtos.ProfileResponse updateProfile(@Valid @RequestBody ProfileDtos.ProfileRequest request) {
        return profileService.updateProfile(requireIndividual(), request);
    }

    @GetMapping("/organization-profile")
    public ResponseEntity<OrganizationDtos.OrganizationProfileResponse> getOrganizationProfile() {
        User user = requireOrganization();
        return organizationProfileService.find(user)
                .map(ResponseEntity::ok)
                .orElseGet(() -> ResponseEntity.noContent().build());
    }

    @PutMapping("/organization-profile")
    public OrganizationDtos.OrganizationProfileResponse updateOrganizationProfile(
            @Valid @RequestBody OrganizationDtos.OrganizationProfileRequest request) {
        return organizationProfileService.update(requireOrganization(), request);
    }

    private User requireIndividual() {
        User user = currentUserProvider.requireUser();
        if (user.getAccountType() == AccountType.ORGANIZATION) {
            throw ApiException.forbidden("Organization accounts manage an organization profile.");
        }
        return user;
    }

    private User requireOrganization() {
        User user = currentUserProvider.requireUser();
        if (user.getAccountType() != AccountType.ORGANIZATION) {
            throw ApiException.forbidden("Only organization accounts can manage an organization profile.");
        }
        return user;
    }
}
