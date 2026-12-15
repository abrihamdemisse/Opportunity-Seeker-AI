package com.dbu.opportunityseeker.service.extraction;

import com.dbu.opportunityseeker.domain.enums.ExtractionStatus;
import com.dbu.opportunityseeker.integration.ai.ExtractionClient;
import com.dbu.opportunityseeker.integration.ai.ExtractedOpportunity;
import com.dbu.opportunityseeker.integration.ai.HeuristicExtractor;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;

/**
 * Chooses the configured AI extractor, validates its output, and falls back to the deterministic
 * extractor when AI is unavailable. Provider failures never break the search (FR-23, SRS 6.2).
 */
@Service
public class OpportunityExtractionService {

    private static final Logger log = LoggerFactory.getLogger(OpportunityExtractionService.class);

    private final List<ExtractionClient> clients;
    private final HeuristicExtractor heuristicExtractor;
    private final ExtractionValidator validator;

    public OpportunityExtractionService(List<ExtractionClient> clients, HeuristicExtractor heuristicExtractor,
                                        ExtractionValidator validator) {
        this.clients = clients;
        this.heuristicExtractor = heuristicExtractor;
        this.validator = validator;
    }

    public ExtractionOutcome extract(String pageTitle, String url, String pageText) {
        boolean aiConfigured = clients.stream().anyMatch(client -> client != heuristicExtractor && client.isConfigured());
        if (aiConfigured) {
            for (ExtractionClient client : clients) {
                if (client == heuristicExtractor || !client.isConfigured()) {
                    continue;
                }
                try {
                    ExtractedOpportunity raw = client.extract(pageTitle, url, pageText);
                    ValidatedExtraction validated = validator.validate(raw, pageTitle);
                    ExtractionStatus status = validated.notes().isEmpty()
                            ? ExtractionStatus.SUCCESS : ExtractionStatus.NEEDS_REVIEW;
                    return new ExtractionOutcome(validated, status, client.providerName(), null);
                } catch (RuntimeException exception) {
                    log.warn("AI extraction failed, using the fallback extractor: {}", exception.getMessage());
                }
            }
        }

        ExtractedOpportunity raw = heuristicExtractor.extract(pageTitle, url, pageText);
        try {
            ValidatedExtraction validated = validator.validate(raw, pageTitle);
            List<String> notes = new ArrayList<>(validated.notes());
            notes.add(aiConfigured
                    ? "AI extraction did not complete. Fields were read from the page directly and need review."
                    : "AI extraction is not configured. Fields were read from the page directly and need review.");
            ValidatedExtraction fallback = new ValidatedExtraction(
                    validated.title(), validated.organizationName(), validated.opportunityType(),
                    validated.description(), validated.eligibilitySummary(), validated.educationLevel(),
                    validated.fieldOfStudy(), validated.minYearsExperience(), validated.experienceLevel(),
                    validated.location(), validated.mode(), validated.deadline(), validated.applicationUrl(),
                    validated.weeklyHours(), validated.skills(), validated.requirements(), notes);
            return new ExtractionOutcome(fallback, ExtractionStatus.PARTIAL, heuristicExtractor.providerName(), null);
        } catch (RuntimeException exception) {
            return new ExtractionOutcome(null, ExtractionStatus.FAILED, heuristicExtractor.providerName(),
                    exception.getMessage());
        }
    }
}
