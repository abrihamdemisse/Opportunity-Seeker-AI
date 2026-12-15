package com.dbu.opportunityseeker.web.dto;

import com.dbu.opportunityseeker.domain.enums.OpportunityMode;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public final class SearchDtos {

    private SearchDtos() {
    }

    public record SearchRequest(
            @NotBlank(message = "Enter a search query.")
            @Size(max = 200, message = "Search query is too long.") String query,
            OpportunityType type,
            @Size(max = 120, message = "Location is too long.") String location,
            OpportunityMode mode,
            LocalDate deadlineBefore,
            @Min(value = 0, message = "Page must be 0 or more.") Integer page,
            @Min(value = 1, message = "Size must be at least 1.")
            @Max(value = 50, message = "Size must be 50 or less.") Integer size) {
    }

    public record SearchResultView(
            OpportunityDtos.OpportunitySummary opportunity,
            MatchDtos.MatchResponse match,
            boolean sampleData) {
    }

    public record SearchResponse(
            String query,
            String provider,
            List<SearchResultView> results,
            List<String> notices,
            int page,
            int size,
            boolean hasMore,
            Instant searchedAt) {
    }

    public record ForYouResponse(
            LocalDate date,
            boolean cached,
            int addedCount,
            List<SearchResultView> results,
            List<String> notices,
            Instant generatedAt) {
    }
}
