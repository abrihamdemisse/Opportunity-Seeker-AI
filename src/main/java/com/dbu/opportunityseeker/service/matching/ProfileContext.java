package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.ExperienceLevel;
import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.enums.ProfileType;

import java.util.Set;

/**
 * Normalized view of a profile used by the matching and eligibility engines.
 * Keys in {@code skills} and {@code interests} are normalized tokens.
 */
public record ProfileContext(
        ProfileType profileType,
        Set<String> skills,
        String educationLevel,
        String fieldOfStudy,
        Integer yearsExperience,
        ExperienceLevel experienceLevel,
        String location,
        OpportunityMode preferredMode,
        Set<OpportunityType> preferredTypes,
        Set<String> interests,
        String goals,
        Integer availableHoursPerWeek) {

    public boolean isEmpty() {
        return skills.isEmpty() && educationLevel == null && fieldOfStudy == null
                && yearsExperience == null && experienceLevel == null && location == null
                && preferredMode == null && preferredTypes.isEmpty() && interests.isEmpty()
                && goals == null && availableHoursPerWeek == null;
    }
}
