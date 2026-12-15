package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.util.EducationLevels;

/** Shared education comparison used by both the matcher and the eligibility checker. */
public final class EducationAssessment {

    private EducationAssessment() {
    }

    public static Integer rankOrNull(String raw) {
        return EducationLevels.rank(raw);
    }

    public static boolean meets(Integer requiredRank, Integer profileRank) {
        return requiredRank != null && profileRank != null && profileRank >= requiredRank;
    }

    public static boolean sameField(String opportunityField, String profileField) {
        if (opportunityField == null || profileField == null) {
            return false;
        }
        String required = opportunityField.toLowerCase(java.util.Locale.ROOT).trim();
        String offered = profileField.toLowerCase(java.util.Locale.ROOT).trim();
        if (required.isEmpty() || offered.isEmpty()) {
            return false;
        }
        return required.contains(offered) || offered.contains(required)
                || java.util.Arrays.stream(required.split("[^a-z0-9]+"))
                        .filter(word -> word.length() > 3)
                        .anyMatch(offered::contains);
    }
}
