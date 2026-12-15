package com.dbu.opportunityseeker.service.extraction;

import com.dbu.opportunityseeker.domain.enums.ExtractionStatus;

public record ExtractionOutcome(
        ValidatedExtraction extraction,
        ExtractionStatus status,
        String provider,
        String error) {
}
