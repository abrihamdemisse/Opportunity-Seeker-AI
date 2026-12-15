package com.dbu.opportunityseeker.service.extraction;

import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.RequirementType;
import com.dbu.opportunityseeker.domain.enums.SkillRequirementLevel;
import com.dbu.opportunityseeker.integration.ai.ExtractedOpportunity;
import com.dbu.opportunityseeker.util.EducationLevels;
import com.dbu.opportunityseeker.util.Texts;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

/**
 * Validates and normalizes AI or heuristic output (FR-09, NFR-05, SRS 10.3).
 * Unknown values stay null. Invalid values are dropped and reported as notes, never repaired by guessing.
 */
@Component
public class ExtractionValidator {

    private static final List<DateTimeFormatter> DATE_FORMATS = List.of(
            DateTimeFormatter.ISO_LOCAL_DATE,
            DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH),
            DateTimeFormatter.ofPattern("yyyy/MM/dd", Locale.ENGLISH));

    private static final Map<String, OpportunityType> TYPE_ALIASES = Map.ofEntries(
            Map.entry("internship", OpportunityType.INTERNSHIP),
            Map.entry("intern", OpportunityType.INTERNSHIP),
            Map.entry("job", OpportunityType.JOB),
            Map.entry("vacancy", OpportunityType.JOB),
            Map.entry("scholarship", OpportunityType.SCHOLARSHIP),
            Map.entry("fellowship", OpportunityType.FELLOWSHIP),
            Map.entry("competition", OpportunityType.COMPETITION),
            Map.entry("hackathon", OpportunityType.HACKATHON),
            Map.entry("training", OpportunityType.TRAINING),
            Map.entry("grant", OpportunityType.GRANT),
            Map.entry("partnership", OpportunityType.PARTNERSHIP),
            Map.entry("collaboration", OpportunityType.PARTNERSHIP),
            Map.entry("event", OpportunityType.EVENT),
            Map.entry("conference", OpportunityType.EVENT),
            Map.entry("research", OpportunityType.RESEARCH),
            Map.entry("volunteer", OpportunityType.VOLUNTEER));

    public ValidatedExtraction validate(ExtractedOpportunity raw, String fallbackTitle) {
        List<String> notes = new ArrayList<>();

        String title = Texts.truncate(Texts.trimToNull(raw.title()), 300);
        if (title == null) {
            title = Texts.truncate(Texts.trimToNull(fallbackTitle), 300);
        }

        OpportunityType type = parseType(raw.opportunityType());
        OpportunityMode mode = parseMode(raw.mode());
        if (raw.mode() != null && mode == OpportunityMode.UNKNOWN) {
            notes.add("The work mode value could not be validated and is shown as unknown.");
        }

        LocalDate deadline = parseDate(raw.deadline());
        if (raw.deadline() != null && deadline == null) {
            notes.add("The stated deadline could not be read reliably and is left unknown.");
        }

        String applicationUrl = null;
        if (raw.applicationUrl() != null && !raw.applicationUrl().isBlank()) {
            if (UrlNormalizer.isHttpUrl(raw.applicationUrl())) {
                applicationUrl = Texts.truncate(raw.applicationUrl(), 1024);
            } else {
                notes.add("The application link was not a valid web address and was removed.");
            }
        }

        Integer weeklyHours = clamp(raw.weeklyHours(), 0, 80);
        if (raw.weeklyHours() != null && weeklyHours == null) {
            notes.add("The weekly hour value was outside the accepted range and is left unknown.");
        }

        Integer minYears = clamp(raw.minYearsExperience(), 0, 60);
        if (raw.minYearsExperience() != null && minYears == null) {
            notes.add("The experience value was outside the accepted range and is left unknown.");
        }

        String educationLevel = Texts.truncate(Texts.trimToNull(raw.educationLevel()), 80);
        if (educationLevel != null && EducationLevels.rank(educationLevel) == null) {
            notes.add("The education value is ambiguous and is kept as stated for review.");
        }

        List<ValidatedExtraction.RequirementSpec> requirements = requirements(raw, notes);
        List<ValidatedExtraction.SkillSpec> skills = skills(raw, notes);

        ValidatedExtraction extraction = new ValidatedExtraction(
                title,
                Texts.truncate(Texts.trimToNull(raw.organizationName()), 200),
                type,
                Texts.truncate(Texts.trimToNull(raw.description()), 4000),
                Texts.truncate(Texts.trimToNull(raw.eligibilitySummary()), 1000),
                educationLevel,
                Texts.truncate(Texts.trimToNull(raw.fieldOfStudy()), 120),
                minYears,
                Texts.truncate(Texts.trimToNull(raw.experienceLevel()), 20),
                Texts.truncate(Texts.trimToNull(raw.location()), 160),
                mode,
                deadline,
                applicationUrl,
                weeklyHours,
                skills,
                requirements,
                notes);

        if (title == null) {
            throw new IllegalArgumentException("The extracted record has no usable title.");
        }
        return extraction;
    }

    private OpportunityType parseType(String value) {
        if (value == null || value.isBlank()) {
            return OpportunityType.OTHER;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT).replace('-', '_').replace(' ', '_');
        try {
            return OpportunityType.valueOf(normalized.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            return TYPE_ALIASES.getOrDefault(normalized, OpportunityType.OTHER);
        }
    }

    private OpportunityMode parseMode(String value) {
        if (value == null || value.isBlank()) {
            return OpportunityMode.UNKNOWN;
        }
        String normalized = value.trim().toLowerCase(Locale.ROOT);
        if (normalized.contains("remote") || normalized.contains("online") || normalized.contains("virtual")) {
            return OpportunityMode.REMOTE;
        }
        if (normalized.contains("hybrid")) {
            return OpportunityMode.HYBRID;
        }
        if (normalized.contains("onsite") || normalized.contains("on-site") || normalized.contains("office")
                || normalized.contains("in person")) {
            return OpportunityMode.ONSITE;
        }
        return OpportunityMode.UNKNOWN;
    }

    private LocalDate parseDate(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        String candidate = value.trim();
        for (DateTimeFormatter formatter : DATE_FORMATS) {
            try {
                return LocalDate.parse(candidate, formatter);
            } catch (DateTimeParseException ignored) {
                // try the next accepted format
            }
        }
        return null;
    }

    private Integer clamp(Integer value, int min, int max) {
        if (value == null) {
            return null;
        }
        return value < min || value > max ? null : value;
    }

    private List<ValidatedExtraction.RequirementSpec> requirements(ExtractedOpportunity raw, List<String> notes) {
        Set<String> mandatoryTexts = new LinkedHashSet<>();
        if (raw.mandatoryRequirements() != null) {
            for (String value : raw.mandatoryRequirements()) {
                String text = Texts.truncate(Texts.trimToNull(value), 300);
                if (text != null) {
                    mandatoryTexts.add(text.toLowerCase(Locale.ROOT));
                }
            }
        }

        Map<String, ValidatedExtraction.RequirementSpec> byText = new LinkedHashMap<>();
        if (raw.requirements() != null) {
            for (String value : raw.requirements()) {
                String text = Texts.truncate(Texts.trimToNull(value), 300);
                if (text == null) {
                    continue;
                }
                boolean mandatory = mandatoryTexts.contains(text.toLowerCase(Locale.ROOT));
                byText.putIfAbsent(text.toLowerCase(Locale.ROOT),
                        new ValidatedExtraction.RequirementSpec(text, inferType(text), mandatory));
            }
        }
        if (raw.mandatoryRequirements() != null) {
            for (String value : raw.mandatoryRequirements()) {
                String text = Texts.truncate(Texts.trimToNull(value), 300);
                if (text != null) {
                    byText.putIfAbsent(text.toLowerCase(Locale.ROOT),
                            new ValidatedExtraction.RequirementSpec(text, inferType(text), true));
                }
            }
        }
        if (byText.size() > 15) {
            notes.add("Some requirements were dropped because the source listed more than 15.");
        }
        return byText.values().stream().limit(15).toList();
    }

    private List<ValidatedExtraction.SkillSpec> skills(ExtractedOpportunity raw, List<String> notes) {
        Map<String, String> byKey = new LinkedHashMap<>();
        if (raw.skills() != null) {
            for (String value : raw.skills()) {
                String name = Texts.truncate(Texts.trimToNull(value), 80);
                if (name == null || name.length() < 2) {
                    continue;
                }
                byKey.putIfAbsent(Texts.normalizeToken(name), name);
            }
        }
        if (byKey.size() > 20) {
            notes.add("Some skills were dropped because the source listed more than 20.");
        }
        return byKey.entrySet().stream()
                .limit(20)
                .map(entry -> new ValidatedExtraction.SkillSpec(entry.getValue(), SkillRequirementLevel.REQUIRED))
                .toList();
    }

    private RequirementType inferType(String text) {
        String lower = text.toLowerCase(Locale.ROOT);
        if (lower.contains("field of study") || lower.contains("degree in") || lower.contains("major in")) {
            return RequirementType.DEGREE_FIELD;
        }
        if (lower.contains("bachelor") || lower.contains("master") || lower.contains("phd")
                || lower.contains("degree") || lower.contains("diploma") || lower.contains("education")) {
            return RequirementType.EDUCATION;
        }
        if (lower.contains("year") && lower.contains("experience")) {
            return RequirementType.EXPERIENCE;
        }
        if (lower.contains("hours") && lower.contains("week")) {
            return RequirementType.AVAILABILITY;
        }
        if (lower.contains("located") || lower.contains("based in") || lower.contains("relocate")
                || lower.contains("reside") || lower.contains("citizen")) {
            return lower.contains("citizen") ? RequirementType.WORK_AUTHORIZATION : RequirementType.LOCATION;
        }
        if (lower.contains("language") || lower.contains("english") || lower.contains("fluent")) {
            return RequirementType.LANGUAGE;
        }
        return RequirementType.OTHER;
    }
}
