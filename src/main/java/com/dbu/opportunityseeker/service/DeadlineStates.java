package com.dbu.opportunityseeker.service;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;

public final class DeadlineStates {

    private DeadlineStates() {
    }

    /**
     * NO_DEADLINE, EXPIRED, DUE_SOON (7 days or fewer) or OPEN.
     * An opportunity with no confirmed deadline is never described as expired (business rule 2).
     */
    public static String of(LocalDate deadline, LocalDate today) {
        if (deadline == null) {
            return "NO_DEADLINE";
        }
        if (deadline.isBefore(today)) {
            return "EXPIRED";
        }
        return ChronoUnit.DAYS.between(today, deadline) <= 7 ? "DUE_SOON" : "OPEN";
    }
}
