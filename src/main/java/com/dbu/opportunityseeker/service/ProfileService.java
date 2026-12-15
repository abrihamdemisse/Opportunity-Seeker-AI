package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.domain.model.IndividualPreferredCategory;
import com.dbu.opportunityseeker.domain.model.IndividualProfile;
import com.dbu.opportunityseeker.domain.model.Interest;
import com.dbu.opportunityseeker.domain.model.Skill;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.model.UserInterest;
import com.dbu.opportunityseeker.domain.model.UserSkill;
import com.dbu.opportunityseeker.domain.repository.IndividualPreferredCategoryRepository;
import com.dbu.opportunityseeker.domain.repository.IndividualProfileRepository;
import com.dbu.opportunityseeker.domain.repository.InterestRepository;
import com.dbu.opportunityseeker.domain.repository.SkillRepository;
import com.dbu.opportunityseeker.domain.repository.UserInterestRepository;
import com.dbu.opportunityseeker.domain.repository.UserSkillRepository;
import com.dbu.opportunityseeker.util.Texts;
import com.dbu.opportunityseeker.web.dto.ProfileDtos;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

@Service
public class ProfileService {

    private final IndividualProfileRepository individualProfileRepository;
    private final UserSkillRepository userSkillRepository;
    private final UserInterestRepository userInterestRepository;
    private final SkillRepository skillRepository;
    private final InterestRepository interestRepository;
    private final IndividualPreferredCategoryRepository preferredCategoryRepository;

    public ProfileService(IndividualProfileRepository individualProfileRepository,
                          UserSkillRepository userSkillRepository,
                          UserInterestRepository userInterestRepository,
                          SkillRepository skillRepository,
                          InterestRepository interestRepository,
                          IndividualPreferredCategoryRepository preferredCategoryRepository) {
        this.individualProfileRepository = individualProfileRepository;
        this.userSkillRepository = userSkillRepository;
        this.userInterestRepository = userInterestRepository;
        this.skillRepository = skillRepository;
        this.interestRepository = interestRepository;
        this.preferredCategoryRepository = preferredCategoryRepository;
    }

    @Transactional(readOnly = true)
    public ProfileDtos.ProfileResponse getProfile(User user) {
        Optional<IndividualProfile> profile = individualProfileRepository.findByUserId(user.getId());
        return toResponse(user, profile.orElse(null));
    }

    @Transactional
    public ProfileDtos.ProfileResponse updateProfile(User user, ProfileDtos.ProfileRequest request) {
        IndividualProfile profile = individualProfileRepository.findByUserId(user.getId())
                .orElseGet(() -> {
                    IndividualProfile created = new IndividualProfile();
                    created.setUser(user);
                    return created;
                });

        profile.setEducationLevel(Texts.truncate(request.educationLevel(), 80));
        profile.setFieldOfStudy(Texts.truncate(request.fieldOfStudy(), 120));
        profile.setInstitution(Texts.truncate(request.institution(), 160));
        profile.setGraduationYear(request.graduationYear());
        profile.setYearsExperience(request.yearsExperience());
        profile.setExperienceLevel(request.experienceLevel());
        profile.setCareerGoals(Texts.truncate(request.careerGoals(), 4000));
        profile.setPreferredLocation(Texts.truncate(request.preferredLocation(), 120));
        profile.setPreferredMode(request.preferredMode());
        profile.setAvailableHoursPerWeek(request.availableHoursPerWeek());
        profile = individualProfileRepository.save(profile);

        syncSkills(user, request.skills());
        syncInterests(user, request.interests());
        syncPreferredTypes(profile, request.preferredTypes());

        return toResponse(user, profile);
    }

    private void syncSkills(User user, List<ProfileDtos.SkillInput> requested) {
        Map<String, ProfileDtos.SkillInput> desired = new LinkedHashMap<>();
        if (requested != null) {
            for (ProfileDtos.SkillInput input : requested) {
                String token = Texts.normalizeToken(input.name());
                if (token != null && !token.isBlank()) {
                    desired.putIfAbsent(token, input);
                }
            }
        }

        List<UserSkill> existing = userSkillRepository.findByUserId(user.getId());
        Map<String, UserSkill> existingByToken = existing.stream()
                .collect(Collectors.toMap(skill -> skill.getSkill().getNormalizedName(), skill -> skill, (a, b) -> a));

        existing.stream()
                .filter(skill -> !desired.containsKey(skill.getSkill().getNormalizedName()))
                .forEach(userSkillRepository::delete);

        for (Map.Entry<String, ProfileDtos.SkillInput> entry : desired.entrySet()) {
            UserSkill userSkill = existingByToken.get(entry.getKey());
            if (userSkill == null) {
                Skill skill = resolveSkill(entry.getValue().name(), entry.getKey());
                userSkill = new UserSkill(user, skill);
            }
            userSkill.setProficiencyLevel(entry.getValue().proficiencyLevel());
            userSkill.setYearsExperience(entry.getValue().yearsExperience());
            userSkillRepository.save(userSkill);
        }
    }

    private void syncInterests(User user, List<String> requested) {
        Set<String> desired = new LinkedHashSet<>();
        if (requested != null) {
            for (String value : requested) {
                String name = Texts.truncate(Texts.trimToNull(value), 80);
                if (name != null) {
                    desired.add(name);
                }
            }
        }
        Map<String, UserInterest> existing = userInterestRepository.findByUserId(user.getId()).stream()
                .collect(Collectors.toMap(
                        interest -> Texts.normalizeToken(interest.getInterest().getName()),
                        interest -> interest, (a, b) -> a));

        existing.entrySet().stream()
                .filter(entry -> desired.stream().noneMatch(name -> Texts.normalizeToken(name).equals(entry.getKey())))
                .map(Map.Entry::getValue)
                .forEach(userInterestRepository::delete);

        for (String name : desired) {
            String token = Texts.normalizeToken(name);
            if (existing.containsKey(token)) {
                continue;
            }
            Interest interest = interestRepository.findByNameIgnoreCase(name)
                    .orElseGet(() -> interestRepository.save(new Interest(name)));
            userInterestRepository.save(new UserInterest(user, interest));
        }
    }

    private void syncPreferredTypes(IndividualProfile profile, List<com.dbu.opportunityseeker.domain.enums.OpportunityType> types) {
        preferredCategoryRepository.deleteByIndividualProfileId(profile.getId());
        if (types == null) {
            return;
        }
        types.stream().filter(Objects::nonNull)
                .filter(type -> type != com.dbu.opportunityseeker.domain.enums.OpportunityType.OTHER)
                .distinct()
                .forEach(type -> preferredCategoryRepository.save(
                        new IndividualPreferredCategory(profile, type.name())));
    }

    private Skill resolveSkill(String displayName, String token) {
        return skillRepository.findByNormalizedName(token)
                .orElseGet(() -> skillRepository.save(new Skill(Texts.truncate(displayName.trim(), 80), token)));
    }

    private ProfileDtos.ProfileResponse toResponse(User user, IndividualProfile profile) {
        List<ProfileDtos.SkillView> skills = userSkillRepository.findByUserId(user.getId()).stream()
                .map(skill -> new ProfileDtos.SkillView(skill.getSkill().getName(),
                        skill.getProficiencyLevel(), skill.getYearsExperience()))
                .toList();
        List<String> interests = userInterestRepository.findByUserId(user.getId()).stream()
                .map(interest -> interest.getInterest().getName())
                .toList();
        List<com.dbu.opportunityseeker.domain.enums.OpportunityType> preferredTypes = profile == null
                ? List.of()
                : preferredCategoryRepository.findByIndividualProfileId(profile.getId()).stream()
                .map(category -> parseType(category.getId().getOpportunityType()))
                .filter(Objects::nonNull)
                .toList();

        List<String> suggestions = new ArrayList<>();
        int filled = 0;
        if (profile != null && profile.getEducationLevel() != null) {
            filled++;
        } else {
            suggestions.add("Add your education level.");
        }
        if (profile != null && profile.getFieldOfStudy() != null) {
            filled++;
        } else {
            suggestions.add("Add your field of study.");
        }
        if (!skills.isEmpty()) {
            filled++;
        } else {
            suggestions.add("Add at least one skill.");
        }
        if (!interests.isEmpty()) {
            filled++;
        } else {
            suggestions.add("Add interests to improve interest matching.");
        }
        if (profile != null && profile.getCareerGoals() != null) {
            filled++;
        } else {
            suggestions.add("Describe your career goals.");
        }
        if (profile != null && profile.getPreferredLocation() != null) {
            filled++;
        } else {
            suggestions.add("Add a preferred location.");
        }
        if (profile != null && profile.getPreferredMode() != null) {
            filled++;
        } else {
            suggestions.add("Choose a preferred work mode.");
        }
        if (profile != null && profile.getAvailableHoursPerWeek() != null) {
            filled++;
        } else {
            suggestions.add("Add your weekly availability.");
        }
        if (!preferredTypes.isEmpty()) {
            filled++;
        } else {
            suggestions.add("Choose the opportunity types you want.");
        }

        int completeness = (int) Math.round(filled * 100.0 / 9.0);
        return new ProfileDtos.ProfileResponse(
                user.getId(),
                user.getEmail(),
                user.getDisplayName(),
                profile == null ? null : profile.getEducationLevel(),
                profile == null ? null : profile.getFieldOfStudy(),
                profile == null ? null : profile.getInstitution(),
                profile == null ? null : profile.getGraduationYear(),
                profile == null ? null : profile.getYearsExperience(),
                profile == null ? null : profile.getExperienceLevel(),
                profile == null ? null : profile.getCareerGoals(),
                profile == null ? null : profile.getPreferredLocation(),
                profile == null ? null : profile.getPreferredMode(),
                profile == null ? null : profile.getAvailableHoursPerWeek(),
                skills,
                interests,
                preferredTypes,
                profile == null ? null : profile.getUpdatedAt(),
                completeness,
                suggestions);
    }

    private com.dbu.opportunityseeker.domain.enums.OpportunityType parseType(String raw) {
        try {
            com.dbu.opportunityseeker.domain.enums.OpportunityType type =
                    com.dbu.opportunityseeker.domain.enums.OpportunityType.valueOf(raw);
            return type == com.dbu.opportunityseeker.domain.enums.OpportunityType.OTHER ? null : type;
        } catch (IllegalArgumentException exception) {
            return null;
        }
    }
}
