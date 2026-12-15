package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.model.OrganizationAreaOfInterest;
import com.dbu.opportunityseeker.domain.model.OrganizationCapability;
import com.dbu.opportunityseeker.domain.model.OrganizationPreferredCategory;
import com.dbu.opportunityseeker.domain.model.OrganizationProfile;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.OrganizationAreaOfInterestRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationCapabilityRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationPreferredCategoryRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationProfileRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.util.Texts;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import com.dbu.opportunityseeker.web.dto.OrganizationDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;

@Service
public class OrganizationProfileService {

    private final OrganizationProfileRepository profileRepository;
    private final OrganizationCapabilityRepository capabilityRepository;
    private final OrganizationAreaOfInterestRepository areaRepository;
    private final OrganizationPreferredCategoryRepository categoryRepository;

    public OrganizationProfileService(OrganizationProfileRepository profileRepository,
                                      OrganizationCapabilityRepository capabilityRepository,
                                      OrganizationAreaOfInterestRepository areaRepository,
                                      OrganizationPreferredCategoryRepository categoryRepository) {
        this.profileRepository = profileRepository;
        this.capabilityRepository = capabilityRepository;
        this.areaRepository = areaRepository;
        this.categoryRepository = categoryRepository;
    }

    @Transactional(readOnly = true)
    public Optional<OrganizationDtos.OrganizationProfileResponse> find(User user) {
        return profileRepository.findByUserId(user.getId()).map(profile -> toResponse(user, profile));
    }

    @Transactional
    public OrganizationDtos.OrganizationProfileResponse update(User user,
                                                               OrganizationDtos.OrganizationProfileRequest request) {
        String website = Texts.truncate(Texts.trimToNull(request.website()), 255);
        if (website != null && !UrlNormalizer.isHttpUrl(website)) {
            throw ApiException.badRequest("The website must start with http:// or https://.");
        }

        OrganizationProfile profile = profileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    OrganizationProfile created = new OrganizationProfile();
                    created.setUser(user);
                    return created;
                });
        profile.setOrganizationName(request.organizationName().trim());
        profile.setSector(Texts.truncate(request.sector(), 120));
        profile.setDescription(Texts.truncate(request.description(), 4000));
        profile.setGoals(Texts.truncate(request.goals(), 4000));
        profile.setNeeds(Texts.truncate(request.needs(), 4000));
        profile.setWebsite(website);
        profile.setLocation(Texts.truncate(request.location(), 120));
        profile = profileRepository.save(profile);

        syncCapabilities(profile, request.capabilities());
        syncAreas(profile, request.areasOfInterest());
        syncCategories(profile, request.preferredCategories());
        return toResponse(user, profile);
    }

    private void syncCapabilities(OrganizationProfile profile, List<String> requested) {
        Set<String> desired = new LinkedHashSet<>();
        if (requested != null) {
            requested.stream()
                    .map(value -> Texts.truncate(Texts.trimToNull(value), 120))
                    .filter(Objects::nonNull)
                    .forEach(desired::add);
        }
        List<OrganizationCapability> existing = capabilityRepository.findByOrganizationProfileId(profile.getId());
        existing.stream()
                .filter(capability -> desired.stream().noneMatch(name -> name.equalsIgnoreCase(capability.getCapabilityName())))
                .forEach(capabilityRepository::delete);
        for (String name : desired) {
            if (existing.stream().anyMatch(capability -> name.equalsIgnoreCase(capability.getCapabilityName()))) {
                continue;
            }
            capabilityRepository.save(new OrganizationCapability(profile, name));
        }
    }

    private void syncAreas(OrganizationProfile profile, List<String> requested) {
        Set<String> desired = new LinkedHashSet<>();
        if (requested != null) {
            requested.stream()
                    .map(value -> Texts.truncate(Texts.trimToNull(value), 120))
                    .filter(Objects::nonNull)
                    .forEach(desired::add);
        }
        List<OrganizationAreaOfInterest> existing = areaRepository.findByOrganizationProfileId(profile.getId());
        existing.stream()
                .filter(area -> desired.stream().noneMatch(name -> name.equalsIgnoreCase(area.getAreaName())))
                .forEach(areaRepository::delete);
        for (String name : desired) {
            if (existing.stream().anyMatch(area -> name.equalsIgnoreCase(area.getAreaName()))) {
                continue;
            }
            areaRepository.save(new OrganizationAreaOfInterest(profile, name));
        }
    }

    private static final Set<com.dbu.opportunityseeker.domain.enums.OpportunityType> ALLOWED_CATEGORIES = Set.of(
            com.dbu.opportunityseeker.domain.enums.OpportunityType.PARTNERSHIP,
            com.dbu.opportunityseeker.domain.enums.OpportunityType.EVENT,
            com.dbu.opportunityseeker.domain.enums.OpportunityType.GRANT,
            com.dbu.opportunityseeker.domain.enums.OpportunityType.RESEARCH);

    private void syncCategories(OrganizationProfile profile, List<com.dbu.opportunityseeker.domain.enums.OpportunityType> categories) {
        categoryRepository.deleteByOrganizationProfileId(profile.getId());
        if (categories == null) {
            return;
        }
        categories.stream().filter(Objects::nonNull)
                .filter(ALLOWED_CATEGORIES::contains)
                .distinct()
                .forEach(category -> categoryRepository.save(
                        new OrganizationPreferredCategory(profile, category.name())));
    }

    private OrganizationDtos.OrganizationProfileResponse toResponse(User user, OrganizationProfile profile) {
        List<String> capabilities = capabilityRepository.findByOrganizationProfileId(profile.getId()).stream()
                .map(OrganizationCapability::getCapabilityName)
                .toList();
        List<String> areasOfInterest = areaRepository.findByOrganizationProfileId(profile.getId()).stream()
                .map(OrganizationAreaOfInterest::getAreaName)
                .toList();
        List<com.dbu.opportunityseeker.domain.enums.OpportunityType> categories = categoryRepository
                .findByOrganizationProfileId(profile.getId()).stream()
                .map(category -> parseType(category.getId().getOpportunityType()))
                .filter(Objects::nonNull)
                .toList();
        return new OrganizationDtos.OrganizationProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                profile.getOrganizationName(),
                profile.getSector(),
                profile.getDescription(),
                profile.getGoals(),
                profile.getNeeds(),
                profile.getWebsite(),
                profile.getLocation(),
                capabilities,
                areasOfInterest,
                categories,
                profile.getUpdatedAt());
    }

    private com.dbu.opportunityseeker.domain.enums.OpportunityType parseType(String raw) {
        try {
            com.dbu.opportunityseeker.domain.enums.OpportunityType type =
                    com.dbu.opportunityseeker.domain.enums.OpportunityType.valueOf(raw);
            return ALLOWED_CATEGORIES.contains(type) ? type : null;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
