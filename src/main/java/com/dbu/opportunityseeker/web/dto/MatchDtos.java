package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.EligibilityStatus;
import com.dbu.opportunityseeker.domain.enums.MatchLevel;
import com.dbu.opportunityseeker.service.matching.CriterionResult;
import com.dbu.opportunityseeker.service.matching.EligibilityEvaluation;
import com.dbu.opportunityseeker.service.matching.EligibilityReason;
import com.dbu.opportunityseeker.service.matching.MatchEvaluation;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;

public final class MatchDtos {

    private MatchDtos() {
    }

    public record MatchResponse(
            BigDecimal score,
            MatchLevel matchLevel,
            String matchLevelLabel,
            List<CriterionResult> criteria,
            EligibilityStatus eligibilityStatus,
            String eligibilityLabel,
            List<EligibilityReason> eligibilityReasons,
            String eligibilityMessage,
            String message,
            Instant calculatedAt) {

        public static MatchResponse from(MatchEvaluation match, EligibilityEvaluation eligibility, Instant calculatedAt) {
            return new MatchResponse(
                    match.score(),
                    match.matchLevel(),
                    label(match.matchLevel()),
                    match.criteria(),
                    eligibility.status(),
                    eligibilityLabel(eligibility.status()),
                    eligibility.reasons(),
                    eligibility.message(),
                    match.message(),
                    calculatedAt);
        }

        private static String label(MatchLevel level) {
            return switch (level) {
                case HIGH -> "High compatibility";
                case MEDIUM -> "Medium compatibility";
                case LOW -> "Low compatibility";
                case INSUFFICIENT -> "Insufficient information";
            };
        }

        private static String eligibilityLabel(EligibilityStatus status) {
            if (status == null) {
                return "Not applicable";
            }
            return switch (status) {
                case ELIGIBLE -> "Eligible";
                case NOT_ELIGIBLE -> "Not eligible";
                case NEEDS_VERIFICATION -> "Needs verification";
            };
        }
    }
}
