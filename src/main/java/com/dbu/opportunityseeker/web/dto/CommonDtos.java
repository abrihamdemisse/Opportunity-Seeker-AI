package com.dbu.opportunityseeker.web.dto;

import java.util.List;

public final class CommonDtos {

    private CommonDtos() {
    }

    public record PageResponse<T>(List<T> items, int page, int size, long totalItems, int totalPages) {
    }

    public record MessageResponse(String message) {
    }

    public record VocabularyResponse(
            List<String> skills,
            List<String> interests,
            List<String> opportunityTypes,
            List<String> modes,
            List<String> educationLevels,
            List<String> experienceLevels,
            List<String> applicationStatuses) {
    }
}
