package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.MatchLevel;

import java.math.BigDecimal;
import java.util.List;

public record MatchEvaluation(
        BigDecimal score,
        MatchLevel matchLevel,
        int matchedCriteria,
        int applicableCriteria,
        List<CriterionResult> criteria,
        String message) {
}
