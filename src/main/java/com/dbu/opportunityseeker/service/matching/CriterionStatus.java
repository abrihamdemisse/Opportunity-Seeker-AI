package com.dbu.opportunityseeker.service.matching;

/**
 * MATCHED and NOT_MATCHED criteria are applicable and counted in the compatibility denominator.
 * UNKNOWN criteria are excluded from the denominator, but each one lowers the score by 0.5%.
 */
public enum CriterionStatus {
    MATCHED,
    NOT_MATCHED,
    UNKNOWN
}
