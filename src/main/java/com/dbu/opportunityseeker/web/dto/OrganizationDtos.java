package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class OrganizationDtos {

    private OrganizationDtos() {
    }

    public record OrganizationProfileRequest(
            @NotBlank(message = "Organization name is required.")
            @Size(max = 160, message = "Organization name is too long.") String organizationName,
            @Size(max = 120, message = "Sector is too long.") String sector,
            @Size(max = 4000, message = "Description is too long.") String description,
            @Size(max = 4000, message = "Goals are too long.") String goals,
            @Size(max = 4000, message = "Needs are too long.") String needs,
            @Size(max = 255, message = "Website is too long.") String website,
            @Size(max = 120, message = "Location is too long.") String location,
            @Size(max = 30, message = "Add no more than 30 capabilities.") List<@NotBlank @Size(max = 120) String> capabilities,
            @Size(max = 30, message = "Add no more than 30 areas of interest.") List<@NotBlank @Size(max = 120) String> areasOfInterest,
            @Size(max = 15, message = "Choose no more than 15 categories.") List<OpportunityType> preferredCategories) {
    }

    public record OrganizationProfileResponse(
            Long userId,
            String email,
            String displayName,
            String organizationName,
            String sector,
            String description,
            String goals,
            String needs,
            String website,
            String location,
            List<String> capabilities,
            List<String> areasOfInterest,
            List<OpportunityType> preferredCategories,
            Instant updatedAt) {
    }
}
