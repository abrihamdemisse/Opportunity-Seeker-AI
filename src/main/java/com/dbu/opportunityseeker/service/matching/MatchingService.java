package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.MatchLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.SkillRequirementLevel;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.OpportunitySkill;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Deterministic compatibility scoring (SRS section 9.3):
 * score = matched applicable criteria / total applicable criteria * 100.
 * Every criterion has equal weight. Unknown criteria are excluded from the denominator,
 * but each unknown criterion lowers the score by 0.5%.
 * The engine is pure and unit-testable (NFR-13).
 */
@Service
public class MatchingService {

    public MatchEvaluation evaluate(ProfileContext profile, Opportunity opportunity, List<OpportunitySkill> skills) {
        List<CriterionResult> criteria = new ArrayList<>();
        criteria.add(skillsCriterion(profile, skills));
        criteria.add(educationCriterion(profile, opportunity));
        criteria.add(experienceCriterion(profile, opportunity));
        criteria.add(locationCriterion(profile, opportunity));
        criteria.add(modeCriterion(profile, opportunity));
        criteria.add(typeCriterion(profile, opportunity));
        criteria.add(interestCriterion(profile, opportunity));
        criteria.add(availabilityCriterion(profile, opportunity));

        long applicable = criteria.stream().filter(criterion -> criterion.status() != CriterionStatus.UNKNOWN).count();
        long matched = criteria.stream().filter(criterion -> criterion.status() == CriterionStatus.MATCHED).count();
        long unknown = criteria.stream().filter(criterion -> criterion.status() == CriterionStatus.UNKNOWN).count();

        if (applicable == 0) {
            return new MatchEvaluation(null, MatchLevel.INSUFFICIENT, 0, 0, criteria,
                    "Insufficient information to score this opportunity. Add profile details or review the source.");
        }

        BigDecimal score = BigDecimal.valueOf(matched)
                .multiply(BigDecimal.valueOf(100))
                .divide(BigDecimal.valueOf(applicable), 2, RoundingMode.HALF_UP);
        score = score.subtract(BigDecimal.valueOf(unknown).multiply(new BigDecimal("0.5")));
        score = score.setScale(2, RoundingMode.HALF_UP);

        MatchLevel level = score.compareTo(BigDecimal.valueOf(80)) >= 0 ? MatchLevel.HIGH
                : score.compareTo(BigDecimal.valueOf(50)) >= 0 ? MatchLevel.MEDIUM
                : MatchLevel.LOW;

        return new MatchEvaluation(score, level, (int) matched, (int) applicable, criteria,
                "This score compares known profile and opportunity data. It is not a probability of acceptance.");
    }

    private CriterionResult skillsCriterion(ProfileContext profile, List<OpportunitySkill> skills) {
        List<String> required = skills.stream()
                .filter(skill -> skill.getRequirementLevel() == SkillRequirementLevel.REQUIRED)
                .map(skill -> skill.getSkill().getNormalizedName())
                .toList();
        List<String> preferred = skills.stream()
                .filter(skill -> skill.getRequirementLevel() == SkillRequirementLevel.PREFERRED)
                .map(skill -> skill.getSkill().getNormalizedName())
                .toList();

        if (skills.isEmpty()) {
            return unknown("SKILLS", "Skills", "The opportunity does not list skills.");
        }
        if (profile.skills().isEmpty()) {
            return unknown("SKILLS", "Skills", "Your profile does not list skills.");
        }

        List<String> compared = required.isEmpty() ? preferred : required;
        Set<String> matched = compared.stream().filter(profile.skills()::contains).collect(Collectors.toCollection(LinkedHashSet::new));
        List<String> missing = compared.stream().filter(skill -> !profile.skills().contains(skill)).toList();

        if (!matched.isEmpty()) {
            StringBuilder evidence = new StringBuilder("Matched skills: ").append(String.join(", ", matched));
            if (!missing.isEmpty()) {
                evidence.append(". Missing from your profile: ").append(String.join(", ", missing));
            }
            return new CriterionResult("SKILLS", "Skills", CriterionStatus.MATCHED, evidence.toString());
        }
        return new CriterionResult("SKILLS", "Skills", CriterionStatus.NOT_MATCHED,
                "None of the stated skills are in your profile: " + String.join(", ", compared));
    }

    private CriterionResult educationCriterion(ProfileContext profile, Opportunity opportunity) {
        Integer requiredRank = EducationAssessment.rankOrNull(opportunity.getEducationLevel());
        Integer profileRank = EducationAssessment.rankOrNull(profile.educationLevel());
        if (requiredRank == null || profileRank == null) {
            return unknown("EDUCATION", "Education", "Education level is not stated on both sides.");
        }
        if (profileRank >= requiredRank) {
            return new CriterionResult("EDUCATION", "Education", CriterionStatus.MATCHED,
                    "Your education level meets the stated requirement (" + opportunity.getEducationLevel() + ").");
        }
        return new CriterionResult("EDUCATION", "Education", CriterionStatus.NOT_MATCHED,
                "The opportunity asks for " + opportunity.getEducationLevel() + "; your profile states "
                        + profile.educationLevel() + ".");
    }

    private CriterionResult experienceCriterion(ProfileContext profile, Opportunity opportunity) {
        if (opportunity.getMinYearsExperience() != null && profile.yearsExperience() != null) {
            boolean enough = profile.yearsExperience() >= opportunity.getMinYearsExperience();
            String evidence = "The opportunity asks for " + opportunity.getMinYearsExperience()
                    + " year(s); your profile states " + profile.yearsExperience() + " year(s).";
            return new CriterionResult("EXPERIENCE", "Experience",
                    enough ? CriterionStatus.MATCHED : CriterionStatus.NOT_MATCHED, evidence);
        }
        ExperienceLevel requiredLevel = ExperienceLevel.parse(opportunity.getExperienceLevel());
        if (requiredLevel != null && profile.experienceLevel() != null) {
            boolean enough = profile.experienceLevel().rank() >= requiredLevel.rank();
            String evidence = "The opportunity targets " + requiredLevel.name().toLowerCase(Locale.ROOT)
                    + " level; your profile states " + profile.experienceLevel().name().toLowerCase(Locale.ROOT) + ".";
            return new CriterionResult("EXPERIENCE", "Experience",
                    enough ? CriterionStatus.MATCHED : CriterionStatus.NOT_MATCHED, evidence);
        }
        return unknown("EXPERIENCE", "Experience", "Experience data is not available on both sides.");
    }

    private CriterionResult locationCriterion(ProfileContext profile, Opportunity opportunity) {
        if (opportunity.getMode() == OpportunityMode.REMOTE) {
            return unknown("LOCATION", "Location", "The opportunity is remote, so location does not restrict it.");
        }
        if (opportunity.getLocation() == null || profile.location() == null) {
            return unknown("LOCATION", "Location", "Location is not stated on both sides.");
        }
        boolean matches = normalizePlace(opportunity.getLocation()).contains(normalizePlace(profile.location()))
                || normalizePlace(profile.location()).contains(normalizePlace(opportunity.getLocation()));
        return new CriterionResult("LOCATION", "Location",
                matches ? CriterionStatus.MATCHED : CriterionStatus.NOT_MATCHED,
                "Opportunity location: " + opportunity.getLocation() + "; your preference: " + profile.location() + ".");
    }

    private CriterionResult modeCriterion(ProfileContext profile, Opportunity opportunity) {
        if (opportunity.getMode() == OpportunityMode.UNKNOWN || profile.preferredMode() == null) {
            return unknown("MODE", "Work mode", "Work mode is not stated on both sides.");
        }
        boolean matches = opportunity.getMode() == profile.preferredMode()
                || opportunity.getMode() == OpportunityMode.HYBRID;
        return new CriterionResult("MODE", "Work mode",
                matches ? CriterionStatus.MATCHED : CriterionStatus.NOT_MATCHED,
                "The opportunity is " + opportunity.getMode().name().toLowerCase(Locale.ROOT)
                        + "; your preference is " + profile.preferredMode().name().toLowerCase(Locale.ROOT) + ".");
    }

    private CriterionResult typeCriterion(ProfileContext profile, Opportunity opportunity) {
        if (profile.preferredTypes().isEmpty()) {
            return unknown("TYPE", "Opportunity type", "Your profile does not list preferred opportunity types.");
        }
        boolean matches = profile.preferredTypes().contains(opportunity.getOpportunityType());
        return new CriterionResult("TYPE", "Opportunity type",
                matches ? CriterionStatus.MATCHED : CriterionStatus.NOT_MATCHED,
                "The opportunity is a " + opportunity.getOpportunityType().name().toLowerCase(Locale.ROOT)
                        + "; your preferred types: " + profile.preferredTypes().stream()
                        .map(type -> type.name().toLowerCase(Locale.ROOT)).sorted().collect(Collectors.joining(", ")) + ".");
    }

    private CriterionResult interestCriterion(ProfileContext profile, Opportunity opportunity) {
        if (profile.interests().isEmpty()) {
            return unknown("INTERESTS", "Interests and goals", "Your profile does not list interests.");
        }
        String haystack = ((nullSafe(opportunity.getTitle()) + " " + nullSafe(opportunity.getDescription()) + " "
                + nullSafe(opportunity.getFieldOfStudy()))).toLowerCase(Locale.ROOT);
        if (haystack.isBlank()) {
            return unknown("INTERESTS", "Interests and goals", "The opportunity has no description to compare.");
        }
        List<String> hits = profile.interests().stream().filter(haystack::contains).toList();
        if (!hits.isEmpty()) {
            return new CriterionResult("INTERESTS", "Interests and goals", CriterionStatus.MATCHED,
                    "Your interests appear in the listing: " + String.join(", ", hits) + ".");
        }
        return new CriterionResult("INTERESTS", "Interests and goals", CriterionStatus.NOT_MATCHED,
                "None of your listed interests appear in the opportunity description.");
    }

    private CriterionResult availabilityCriterion(ProfileContext profile, Opportunity opportunity) {
        if (opportunity.getWeeklyHours() == null || profile.availableHoursPerWeek() == null) {
            return unknown("AVAILABILITY", "Availability", "Weekly hours are not stated on both sides.");
        }
        boolean matches = profile.availableHoursPerWeek() >= opportunity.getWeeklyHours();
        return new CriterionResult("AVAILABILITY", "Availability",
                matches ? CriterionStatus.MATCHED : CriterionStatus.NOT_MATCHED,
                "The opportunity needs about " + opportunity.getWeeklyHours() + " hours per week; you have "
                        + profile.availableHoursPerWeek() + " hours.");
    }

    private String normalizePlace(String place) {
        return place == null ? "" : place.toLowerCase(Locale.ROOT).replaceAll("[^a-z ]", " ").replaceAll("\\s+", " ").trim();
    }

    private String nullSafe(String value) {
        return Objects.toString(value, "");
    }

    private CriterionResult unknown(String code, String label, String evidence) {
        return new CriterionResult(code, label, CriterionStatus.UNKNOWN, evidence);
    }

    /** Used by the search pipeline to keep only usable links. */
    public static boolean hasUsableSource(Opportunity opportunity) {
        return opportunity.getSources() != null && !opportunity.getSources().isEmpty()
                && UrlNormalizer.isHttpUrl(opportunity.getSources().get(0).getSourceUrl());
    }
}
