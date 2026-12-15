package com.dbu.opportunityseeker.service;

import com.dbu.opportunityseeker.config.AppProperties;
import com.dbu.opportunityseeker.domain.enums.ExtractionStatus;
import com.dbu.opportunityseeker.domain.enums.OpportunityType;
import com.dbu.opportunityseeker.domain.model.Opportunity;
import com.dbu.opportunityseeker.domain.model.SearchHistory;
import com.dbu.opportunityseeker.domain.model.User;
import com.dbu.opportunityseeker.domain.repository.OpportunityRepository;
import com.dbu.opportunityseeker.domain.repository.SearchHistoryRepository;
import com.dbu.opportunityseeker.error.ApiException;
import com.dbu.opportunityseeker.integration.fetch.FetchedPage;
import com.dbu.opportunityseeker.integration.fetch.PageFetcher;
import com.dbu.opportunityseeker.integration.search.SearchHit;
import com.dbu.opportunityseeker.integration.search.SearchProviderException;
import com.dbu.opportunityseeker.integration.search.WebSearchProvider;
import com.dbu.opportunityseeker.service.extraction.ExtractionOutcome;
import com.dbu.opportunityseeker.service.extraction.OpportunityExtractionService;
import com.dbu.opportunityseeker.util.OpportunityUrlFilter;
import com.dbu.opportunityseeker.util.OrganizationTypes;
import com.dbu.opportunityseeker.util.UrlNormalizer;
import com.dbu.opportunityseeker.web.dto.SearchDtos;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.Instant;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;

/**
 * Runs the live search-to-match workflow (SRS 6.1): search API, normalization, page retrieval,
 * AI extraction, validation, matching and eligibility. Provider failures produce controlled errors
 * while stored records stay available.
 */
@Service
public class OpportunityDiscoveryService {

    private static final Logger log = LoggerFactory.getLogger(OpportunityDiscoveryService.class);
    private static final Duration CACHE_TTL = Duration.ofHours(24);

    private final List<WebSearchProvider> providers;
    private final AppProperties properties;
    private final PageFetcher pageFetcher;
    private final OpportunityExtractionService extractionService;
    private final OpportunityIngestionService ingestionService;
    private final OpportunityRepository opportunityRepository;
    private final SearchHistoryRepository searchHistoryRepository;
    private final OpportunityResultAssembler resultAssembler;

    public OpportunityDiscoveryService(List<WebSearchProvider> providers,
                                      AppProperties properties,
                                      PageFetcher pageFetcher,
                                      OpportunityExtractionService extractionService,
                                      OpportunityIngestionService ingestionService,
                                      OpportunityRepository opportunityRepository,
                                      SearchHistoryRepository searchHistoryRepository,
                                      OpportunityResultAssembler resultAssembler) {
        this.providers = providers;
        this.properties = properties;
        this.pageFetcher = pageFetcher;
        this.extractionService = extractionService;
        this.ingestionService = ingestionService;
        this.opportunityRepository = opportunityRepository;
        this.searchHistoryRepository = searchHistoryRepository;
        this.resultAssembler = resultAssembler;
    }

    public SearchDtos.SearchResponse search(SearchDtos.SearchRequest request, User user) {
        return search(request, user, Set.of());
    }

    /**
     * Runs a live search and skips any hit whose canonical URL is in {@code excludedCanonicalUrls}.
     * Used by the daily "For you" refresh to ignore records already shown today.
     */
    public SearchDtos.SearchResponse search(SearchDtos.SearchRequest request, User user,
                                            Set<String> excludedCanonicalUrls) {
        String query = request.query().trim();
        if (query.isEmpty()) {
            throw ApiException.badRequest("Enter a search query.");
        }
        int requestedPage = request.page() == null ? 0 : Math.max(request.page(), 0);
        int requestedSize = request.size() == null ? 12 : Math.min(Math.max(request.size(), 1), 50);
        WebSearchProvider provider = resolveProvider();
        Set<String> excluded = excludedCanonicalUrls == null ? Set.of() : excludedCanonicalUrls;
        int providerCount = excluded.isEmpty()
                ? properties.search().maxResults()
                : Math.max(properties.search().maxResults(), 50);

        List<SearchHit> hits;
        try {
            hits = provider.search(buildProviderQuery(query, request), providerCount);
        } catch (SearchProviderException exception) {
            if (exception.isNotConfigured()) {
                throw ApiException.providerUnavailable("SEARCH_PROVIDER_NOT_CONFIGURED",
                        "Live search is not configured on this server.");
            }
            throw ApiException.providerUnavailable("SEARCH_PROVIDER_ERROR",
                    "The search service did not respond. Check your connection and retry.");
        }

        Map<String, SearchHit> uniqueHits = new LinkedHashMap<>();
        for (SearchHit hit : hits) {
            String canonical = UrlNormalizer.canonicalize(hit.url());
            if (canonical == null || hit.title() == null || hit.title().isBlank()) {
                continue;
            }
            if (OpportunityUrlFilter.isProfileOrPersonPage(hit.url())) {
                continue;
            }
            if (excluded.contains(canonical)) {
                continue;
            }
            if (request.type() != null && !matchesFilterHint(hit, request)) {
                continue;
            }
            uniqueHits.putIfAbsent(canonical, hit);
        }

        Set<String> notices = new LinkedHashSet<>();
        List<Long> opportunityIds = new ArrayList<>();
        int fetchedPages = 0;
        int unreachable = 0;
        boolean fallbackUsed = false;

        for (SearchHit hit : uniqueHits.values()) {
            String canonical = UrlNormalizer.canonicalize(hit.url());
            Optional<Opportunity> cached = opportunityRepository.findByCanonicalUrl(canonical)
                    .filter(existing -> existing.getUpdatedAt().isAfter(Instant.now().minus(CACHE_TTL)));

            if (cached.isPresent()) {
                if (cached.get().getOpportunityType() != OpportunityType.OTHER
                        && OrganizationTypes.allows(user, cached.get().getOpportunityType())) {
                    opportunityIds.add(cached.get().getId());
                }
                continue;
            }

            if (fetchedPages >= properties.fetch().maxPagesPerSearch()) {
                notices.add("Only the first " + properties.fetch().maxPagesPerSearch()
                        + " results were processed. Refine the query for more specific results.");
                break;
            }
            fetchedPages++;

            FetchedPage page = pageFetcher.fetch(hit.url());
            if (!page.accessible()) {
                unreachable++;
                String fallbackText = hit.snippet();
                FetchedPage pageForExtraction = new FetchedPage(page.url(), false,
                        hit.title(), fallbackText, page.error());
                if (fallbackText != null && !fallbackText.isBlank()) {
                    ExtractionOutcome outcome = extractionService.extract(
                            hit.title(), hit.url(), fallbackText);
                    if (outcome.extraction() != null) {
                        Optional<Opportunity> duplicate = ingestionService.findLikelyDuplicate(outcome.extraction());
                        Opportunity opportunity = duplicate
                                .map(existing -> ingestionService.attachAdditionalSource(existing, hit, pageForExtraction, outcome.status()))
                                .orElseGet(() -> ingestionService.store(hit, pageForExtraction, outcome));
                        if (opportunity.getOpportunityType() != OpportunityType.OTHER
                                && OrganizationTypes.allows(user, opportunity.getOpportunityType())) {
                            opportunityIds.add(opportunity.getId());
                        }
                        continue;
                    }
                }
                ingestionService.storeWithoutPage(hit, page.error());
                continue;
            }

            ExtractionOutcome outcome = extractionService.extract(
                    page.htmlTitle() == null ? hit.title() : page.htmlTitle(), hit.url(), page.text());
            if (outcome.extraction() == null) {
                unreachable++;
                notices.add("A page could not be converted into a structured record. The source link is kept.");
                ingestionService.storeWithoutPage(hit, outcome.error());
                continue;
            }
            if (outcome.status() == ExtractionStatus.PARTIAL
                    || outcome.status() == ExtractionStatus.FAILED) {
                fallbackUsed = true;
            }

            Optional<Opportunity> duplicate = ingestionService.findLikelyDuplicate(outcome.extraction());
            Opportunity opportunity = duplicate
                    .map(existing -> ingestionService.attachAdditionalSource(existing, hit, page, outcome.status()))
                    .orElseGet(() -> ingestionService.store(hit, page, outcome));
            if (opportunity.getOpportunityType() != OpportunityType.OTHER
                    && OrganizationTypes.allows(user, opportunity.getOpportunityType())) {
                opportunityIds.add(opportunity.getId());
            }
        }

        if (unreachable > 0) {
            notices.add("Some pages could not be read. Their snippet text is shown and marked partial.");
        }
        if (fallbackUsed) {
            notices.add("Some records were read without full AI extraction. Review the source before you apply.");
        }
        if (opportunityIds.isEmpty()) {
            notices.add("No results were found for this query. Try different keywords or filters.");
        }
        notices.add("Always confirm deadlines and requirements on the official source page.");

        int totalResults = opportunityIds.size();
        int fromIndex = Math.min(requestedPage * requestedSize, totalResults);
        int toIndex = Math.min(fromIndex + requestedSize, totalResults);
        List<Long> pageIds = opportunityIds.subList(fromIndex, toIndex);

        List<SearchDtos.SearchResultView> results = new ArrayList<>();
        for (Long id : pageIds) {
            results.add(resultAssembler.toSearchResult(id, user));
        }

        saveHistory(query, request, user, results.size());
        return new SearchDtos.SearchResponse(query, provider.name(), results, List.copyOf(notices),
                requestedPage, requestedSize, toIndex < totalResults, Instant.now());
    }

    private WebSearchProvider resolveProvider() {
        String configured = properties.search().provider();
        if (configured == null || configured.isBlank() || configured.equalsIgnoreCase("none")) {
            throw ApiException.providerUnavailable("SEARCH_PROVIDER_NOT_CONFIGURED",
                    "Live search is not configured on this server. Set SEARCH_PROVIDER and its API key, "
                            + "or browse the sample records.");
        }
        WebSearchProvider provider = providers.stream()
                .filter(candidate -> candidate.name().equalsIgnoreCase(configured.trim()))
                .findFirst()
                .orElseThrow(() -> ApiException.providerUnavailable("SEARCH_PROVIDER_NOT_CONFIGURED",
                        "The configured search provider is not available."));
        if (!provider.isConfigured()) {
            throw ApiException.providerUnavailable("SEARCH_PROVIDER_NOT_CONFIGURED",
                    "The " + provider.name() + " search key is missing. Add it to the server environment "
                            + "or browse the sample records.");
        }
        return provider;
    }

    private String buildProviderQuery(String query, SearchDtos.SearchRequest request) {
        StringBuilder builder = new StringBuilder(query);
        if (request.type() != null) {
            builder.append(' ').append(request.type().name().toLowerCase(Locale.ROOT).replace('_', ' '));
        }
        if (request.location() != null && !request.location().isBlank()) {
            builder.append(' ').append(request.location().trim());
        }
        if (request.mode() != null) {
            builder.append(' ').append(request.mode().name().toLowerCase(Locale.ROOT));
        }
        return builder.toString();
    }

    private boolean matchesFilterHint(SearchHit hit, SearchDtos.SearchRequest request) {
        if (request.location() == null || request.location().isBlank()) {
            return true;
        }
        String haystack = (hit.title() + " " + hit.snippet()).toLowerCase(Locale.ROOT);
        String location = request.location().trim().toLowerCase(Locale.ROOT);
        return haystack.contains(location) || hit.title().toLowerCase(Locale.ROOT).contains(location);
    }

    private void saveHistory(String query, SearchDtos.SearchRequest request, User user, int resultCount) {
        try {
            SearchHistory history = new SearchHistory();
            history.setUser(user);
            history.setQueryText(query.length() > 300 ? query.substring(0, 300) : query);
            history.setCategoryFilter(request.type() == null ? null : request.type().name());
            history.setLocationFilter(request.location());
            history.setResultCount(resultCount);
            searchHistoryRepository.save(history);
        } catch (RuntimeException exception) {
            log.warn("Could not store search history: {}", exception.getMessage());
        }
    }
}
