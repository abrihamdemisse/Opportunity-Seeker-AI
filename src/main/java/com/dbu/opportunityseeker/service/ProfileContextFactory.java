package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.enums.AccountType;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.ProfileType;
import com.dbu.opportunityseeker.domain.model.IndividualProfile;
import com.dbu.opportunityseeker.domain.model.OrganizationProfile;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.IndividualPreferredCategoryRepository;
import com.dbu.opportunityseeker.domain.repository.IndividualProfileRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationAreaOfInterestRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationCapabilityRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationPreferredCategoryRepository;
import com.dbu.opportunityseeker.domain.repository.OrganizationProfileRepository;
import com.dbu.opportunityseeker.domain.repository.UserInterestRepository;
import com.dbu.opportunityseeker.domain.repository.UserSkillRepository;
import com.dbu.opportunityseeker.service.matching.ProfileContext;
import com.dbu.opportunityseeker.util.Texts;
import org.springframework.stereotype.Component;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Component
public class ProfileContextFactory {

    private final IndividualProfileRepository individualProfileRepository;
    private final OrganizationProfileRepository organizationProfileRepository;
    private final UserSkillRepository userSkillRepository;
    private final UserInterestRepository userInterestRepository;
    private final IndividualPreferredCategoryRepository individualPreferredCategoryRepository;
    private final OrganizationCapabilityRepository organizationCapabilityRepository;
    private final OrganizationAreaOfInterestRepository organizationAreaRepository;
    private final OrganizationPreferredCategoryRepository organizationPreferredCategoryRepository;

    public ProfileContextFactory(IndividualProfileRepository individualProfileRepository,
                                 OrganizationProfileRepository organizationProfileRepository,
                                 UserSkillRepository userSkillRepository,
                                 UserInterestRepository userInterestRepository,
                                 IndividualPreferredCategoryRepository individualPreferredCategoryRepository,
                                 OrganizationCapabilityRepository organizationCapabilityRepository,
                                 OrganizationAreaOfInterestRepository organizationAreaRepository,
                                 OrganizationPreferredCategoryRepository organizationPreferredCategoryRepository) {
        this.individualProfileRepository = individualProfileRepository;
        this.organizationProfileRepository = organizationProfileRepository;
        this.userSkillRepository = userSkillRepository;
        this.userInterestRepository = userInterestRepository;
        this.individualPreferredCategoryRepository = individualPreferredCategoryRepository;
        this.organizationCapabilityRepository = organizationCapabilityRepository;
        this.organizationAreaRepository = organizationAreaRepository;
        this.organizationPreferredCategoryRepository = organizationPreferredCategoryRepository;
    }

    public Optional<ProfileContext> forUser(User user) {
        if (user == null) {
            return Optional.empty();
        }
        return user.getAccountType() == AccountType.ORGANIZATION
                ? organizationContext(user)
                : individualContext(user);
    }

    private Optional<ProfileContext> individualContext(User user) {
        Optional<IndividualProfile> profile = individualProfileRepository.findByUserId(user.getId());
        Set<String> skills = userSkillRepository.findByUserId(user.getId()).stream()
                .map(userSkill -> userSkill.getSkill().getNormalizedName())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> interests = userInterestRepository.findByUserId(user.getId()).stream()
                .map(userInterest -> Texts.normalizeToken(userInterest.getInterest().getName()))
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<OpportunityType> preferredTypes = profile
                .map(value -> individualPreferredCategoryRepository.findByIndividualProfileId(value.getId()).stream()
                        .map(category -> parseType(category.getId().getOpportunityType()))
                        .filter(type -> type != null)
                        .collect(Collectors.toCollection(LinkedHashSet::new)))
                .orElseGet(LinkedHashSet::new);

        if (profile.isEmpty() && skills.isEmpty() && interests.isEmpty()) {
            return Optional.empty();
        }

        IndividualProfile value = profile.orElse(null);
        ProfileContext context = new ProfileContext(
                ProfileType.INDIVIDUAL,
                skills,
                value == null ? null : value.getEducationLevel(),
                value == null ? null : value.getFieldOfStudy(),
                value == null ? null : value.getYearsExperience(),
                value == null ? null : value.getExperienceLevel(),
                value == null ? null : value.getPreferredLocation(),
                value == null ? null : value.getPreferredMode(),
                preferredTypes,
                interests,
                value == null ? null : value.getCareerGoals(),
                value == null ? null : value.getAvailableHoursPerWeek());
        return context.isEmpty() ? Optional.empty() : Optional.of(context);
    }

    private Optional<ProfileContext> organizationContext(User user) {
        Optional<OrganizationProfile> profile = organizationProfileRepository.findByUserId(user.getId());
        if (profile.isEmpty()) {
            return Optional.empty();
        }
        OrganizationProfile value = profile.get();
        Set<String> capabilities = organizationCapabilityRepository.findByOrganizationProfileId(value.getId()).stream()
                .map(capability -> Texts.normalizeToken(capability.getCapabilityName()))
                .filter(capability -> capability != null && !capability.isBlank())
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<OpportunityType> preferredTypes = organizationPreferredCategoryRepository
                .findByOrganizationProfileId(value.getId()).stream()
                .map(category -> parseType(category.getId().getOpportunityType()))
                .filter(type -> type != null)
                .collect(Collectors.toCollection(LinkedHashSet::new));
        Set<String> interests = new LinkedHashSet<>();
        if (value.getSector() != null && !value.getSector().isBlank()) {
            interests.add(Texts.normalizeToken(value.getSector()));
        }
        organizationAreaRepository.findByOrganizationProfileId(value.getId()).stream()
                .map(area -> Texts.normalizeToken(area.getAreaName()))
                .filter(area -> area != null && !area.isBlank())
                .forEach(interests::add);
        if (value.getNeeds() != null) {
            for (String part : value.getNeeds().split("[\\n,;.]+")) {
                String token = Texts.normalizeToken(part);
                if (token != null && !token.isBlank()) {
                    interests.add(token);
                }
            }
        }

        return Optional.of(new ProfileContext(
                ProfileType.ORGANIZATION,
                capabilities,
                null,
                null,
                null,
                null,
                value.getLocation(),
                null,
                preferredTypes,
                interests,
                value.getGoals(),
                null));
    }

    private OpportunityType parseType(String raw) {
        try {
            return OpportunityType.valueOf(raw);
        } catch (IllegalArgumentException | NullPointerException exception) {
            return null;
        }
    }

    public List<String> capabilityNames(Long organizationProfileId) {
        return organizationCapabilityRepository.findByOrganizationProfileId(organizationProfileId).stream()
                .map(capability -> capability.getCapabilityName())
                .toList();
    }
}
