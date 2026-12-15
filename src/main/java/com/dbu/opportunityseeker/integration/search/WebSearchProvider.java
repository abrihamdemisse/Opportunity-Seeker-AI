package com.dbu.opportunityseeker.integration.search;

import java.util.List;

/**
 * Search API abstraction (SRS 10.1). Implementations must call a permitted search API and must
 * never scrape search-engine result HTML. Providers are isolated behind this interface so a
 * failure stays controlled (SRS 10.4).
 */
public interface WebSearchProvider {

    String name();

    boolean isConfigured();

    List<SearchHit> search(String query, int maxResults) throws SearchProviderException;
}
