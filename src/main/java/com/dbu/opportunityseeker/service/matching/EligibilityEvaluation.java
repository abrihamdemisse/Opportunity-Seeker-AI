package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.EligibilityStatus;

import java.util.List;

public record EligibilityEvaluation(EligibilityStatus status, List<EligibilityReason> reasons, String message) {
}
