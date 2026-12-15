package com.dbu.opportunityseeker.integration.search;

/** One normalized search result returned by a provider (FR-06). */
public record SearchHit(String title, String url, String snippet, String providerName) {
}
