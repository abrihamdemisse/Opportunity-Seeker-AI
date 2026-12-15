package com.dbu.opportunityseeker.service.matching;

/**
 * MATCHED and NOT_MATCHED criteria are applicable and counted in the compatibility denominator.
 * UNKNOWN criteria are excluded, so missing data never lowers a score (SRS section 9.3).
 */
public enum CriterionStatus {
    MATCHED,
    NOT_MATCHED,
    UNKNOWN
}
