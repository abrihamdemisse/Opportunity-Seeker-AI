package com.dbu.opportunityseeker.service.matching;

import com.dbu.opportunityseeker.domain.enums.EligibilityStatus;

public record EligibilityReason(String requirement, EligibilityStatus status, String detail) {
}
