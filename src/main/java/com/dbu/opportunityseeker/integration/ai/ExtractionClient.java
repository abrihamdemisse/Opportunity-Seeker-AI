package com.dbu.opportunityseeker.integration.ai;

public interface ExtractionClient {

    boolean isConfigured();

    String providerName();

    ExtractedOpportunity extract(String title, String url, String pageText);
}
