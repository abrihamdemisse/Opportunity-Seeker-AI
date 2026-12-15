package com.dbu.opportunityseeker.integration.fetch;

public record FetchedPage(String url, boolean accessible, String htmlTitle, String text, String error) {

    public static FetchedPage unavailable(String url, String error) {
        return new FetchedPage(url, false, null, null, error);
    }
}
