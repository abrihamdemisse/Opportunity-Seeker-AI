package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.ProficiencyLevel;
import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class ProfileDtos {

    private ProfileDtos() {
    }

    public record SkillInput(
            @NotBlank(message = "Skill name is required.")
            @Size(max = 80, message = "Skill name is too long.")
            String name,

            ProficiencyLevel proficiencyLevel,

            @DecimalMin(value = "0.0", message = "Years of experience cannot be negative.")
            @DecimalMax(value = "60.0", message = "Years of experience is too large.")
            BigDecimal yearsExperience) {
    }

    public record ProfileRequest(
            @Size(max = 80, message = "Education level is too long.") String educationLevel,
            @Size(max = 120, message = "Field of study is too long.") String fieldOfStudy,
            @Size(max = 160, message = "Institution is too long.") String institution,
            @Min(value = 1950, message = "Enter a valid graduation year.")
            @Max(value = 2100, message = "Enter a valid graduation year.") Integer graduationYear,
            @Min(value = 0, message = "Years of experience cannot be negative.")
            @Max(value = 60, message = "Years of experience is too large.") Integer yearsExperience,
            ExperienceLevel experienceLevel,
            @Size(max = 4000, message = "Career goals are too long.") String careerGoals,
            @Size(max = 120, message = "Preferred location is too long.") String preferredLocation,
            OpportunityMode preferredMode,
            @Min(value = 0, message = "Hours per week cannot be negative.")
            @Max(value = 168, message = "Hours per week cannot exceed 168.") Integer availableHoursPerWeek,
            @Size(max = 50, message = "Add no more than 50 skills.") List<@Valid SkillInput> skills,
            @Size(max = 30, message = "Add no more than 30 interests.") List<@NotBlank @Size(max = 80) String> interests,
            @Size(max = 15, message = "Choose no more than 15 preferred types.") List<OpportunityType> preferredTypes) {
    }

    public record SkillView(String name, ProficiencyLevel proficiencyLevel, BigDecimal yearsExperience) {
    }

    public record ProfileResponse(
            Long userId,
            String email,
            String displayName,
            String educationLevel,
            String fieldOfStudy,
            String institution,
            Integer graduationYear,
            Integer yearsExperience,
            ExperienceLevel experienceLevel,
            String careerGoals,
            String preferredLocation,
            OpportunityMode preferredMode,
            Integer availableHoursPerWeek,
            List<SkillView> skills,
            List<String> interests,
            List<OpportunityType> preferredTypes,
            Instant updatedAt,
            int completeness,
            List<String> suggestions) {
    }
}
