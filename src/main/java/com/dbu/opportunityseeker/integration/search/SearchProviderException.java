package com.dbu.opportunityseeker.integration.search;

public class SearchProviderException extends RuntimeException {

    private final boolean notConfigured;

    public SearchProviderException(String message) {
        this(message, false);
    }

    public SearchProviderException(String message, boolean notConfigured) {
        super(message);
        this.notConfigured = notConfigured;
    }

    public boolean isNotConfigured() {
        return notConfigured;
    }
}
