package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.ApplicationStatus;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.util.List;

public final class SavedDtos {

    private SavedDtos() {
    }

    public record SaveRequest(@NotNull(message = "Opportunity id is required.") Long opportunityId) {
    }

    public record StatusRequest(@NotNull(message = "Choose an application status.") ApplicationStatus applicationStatus) {
    }

    public record NoteRequest(
            @NotBlank(message = "Note text is required.")
            @Size(max = 4000, message = "Note is too long.") String noteText) {
    }

    public record NoteView(Long id, String noteText, Instant createdAt, Instant updatedAt) {
    }

    public record SavedView(
            Long id,
            ApplicationStatus applicationStatus,
            Instant savedAt,
            Instant updatedAt,
            OpportunityDtos.OpportunitySummary opportunity,
            List<NoteView> notes) {
    }
}
