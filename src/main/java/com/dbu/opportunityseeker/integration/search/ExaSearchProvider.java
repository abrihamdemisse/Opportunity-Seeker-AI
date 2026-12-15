package com.dbu.opportunityseeker.integration.search;

import com.dbu.opportunityseeker.config.AppProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Component
public class ExaSearchProvider implements WebSearchProvider {

    private static final Logger log = LoggerFactory.getLogger(ExaSearchProvider.class);
    private static final List<String> EXCLUDED_DOMAINS = List.of(
            "facebook.com", "instagram.com", "twitter.com", "x.com", "tiktok.com", "threads.net",
            "pinterest.com", "snapchat.com");

    private final RestClient client;
    private final AppProperties.Provider config;

    public ExaSearchProvider(@Qualifier("searchRestClient") RestClient client, AppProperties properties) {
        this.client = client;
        this.config = properties.search().exa();
    }

    @Override
    public String name() {
        return "exa";
    }

    @Override
    public boolean isConfigured() {
        return config != null && config.configured() && config.endpoint() != null;
    }

    @Override
    public List<SearchHit> search(String query, int maxResults) {
        if (!isConfigured()) {
            throw new SearchProviderException("The search provider is not configured.", true);
        }
        int count = Math.min(Math.max(maxResults, 1), 50);
        // Ask for extra results because social/profile pages are filtered out after the search.
        int fetchCount = Math.min(50, count * 2);
        Map<String, Object> body = Map.of(
                "query", query,
                "type", "auto",
                "numResults", fetchCount,
                "excludeDomains", EXCLUDED_DOMAINS,
                "contents", Map.of("highlights", true, "text", Map.of("maxCharacters", 4000)));

        try {
            ExaResponse response = client.post()
                    .uri(config.endpoint())
                    .header("x-api-key", config.apiKey())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(body)
                    .retrieve()
                    .body(ExaResponse.class);
            if (response == null || response.results() == null) {
                return List.of();
            }
            List<SearchHit> hits = new ArrayList<>();
            response.results().forEach(result -> hits.add(new SearchHit(
                    result.title(), result.url(), snippet(result), "Exa")));
            return hits;
        } catch (RuntimeException exception) {
            log.warn("Exa search failed: {}", exception.getMessage());
            throw new SearchProviderException("The search service did not respond. Please retry.", false);
        }
    }

    private static String snippet(ExaResponse.Result result) {
        if (result.highlights() != null && !result.highlights().isEmpty()) {
            return String.join(" ", result.highlights());
        }
        if (result.text() != null && !result.text().isBlank()) {
            return result.text();
        }
        return "";
    }

    record ExaResponse(List<Result> results) {
        record Result(String title, String url, List<String> highlights, String text) {
        }
    }
}
