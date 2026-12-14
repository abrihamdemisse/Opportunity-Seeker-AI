package com.dbu.opportunityseeker.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Locale;

/**
 * Detects search results that are person or profile pages (for example a LinkedIn profile or an
 * Upwork freelancer profile), so only opportunity postings are kept.
 */
public final class OpportunityUrlFilter {

    private OpportunityUrlFilter() {
    }

    public static boolean isProfileOrPersonPage(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return false;
        }
        URI uri;
        try {
            uri = new URI(rawUrl.trim());
        } catch (URISyntaxException exception) {
            return false;
        }
        String host = uri.getHost();
        if (host == null) {
            return false;
        }
        host = host.toLowerCase(Locale.ROOT);
        if (host.startsWith("www.")) {
            host = host.substring(4);
        }
        String path = uri.getPath() == null ? "" : uri.getPath().toLowerCase(Locale.ROOT);
        String query = uri.getQuery() == null ? "" : uri.getQuery().toLowerCase(Locale.ROOT);

        if (host.equals("linkedin.com") || host.endsWith(".linkedin.com")) {
            // Job postings are opportunities; profiles, posts, feeds and company pages are not.
            return !(path.startsWith("/jobs") || path.startsWith("/jobs/"));
        }
        if (host.equals("upwork.com") || host.endsWith(".upwork.com")) {
            return path.startsWith("/freelancers") || path.contains("/freelancers/")
                    || path.startsWith("/talent") || path.contains("/talent/")
                    || path.startsWith("/profile") || path.startsWith("/nx/search/talent");
        }
        if (host.equals("freelancer.com") || host.endsWith(".freelancer.com")) {
            return path.startsWith("/u/") || path.startsWith("/freelancers") || path.startsWith("/profile");
        }
        if (host.equals("fiverr.com") || host.endsWith(".fiverr.com")
                || host.equals("peopleperhour.com") || host.endsWith(".peopleperhour.com")) {
            return true;
        }
        if (host.equals("facebook.com") || host.equals("instagram.com") || host.equals("x.com")
                || host.equals("twitter.com") || host.equals("tiktok.com") || host.equals("threads.net")
                || host.equals("pinterest.com") || host.equals("snapchat.com")) {
            return true;
        }
        if ((host.equals("github.com") || host.equals("gitlab.com") || host.equals("bitbucket.org"))
                && segmentCount(path) == 1) {
            return true;
        }
        if ((host.equals("youtube.com") || host.equals("m.youtube.com"))
                && (path.startsWith("/@") || path.startsWith("/channel/") || path.startsWith("/user/")
                || path.startsWith("/c/"))) {
            return true;
        }
        if ((host.equals("wellfound.com") || host.equals("angel.co") || host.equals("dribbble.com")
                || host.equals("behance.net") || host.equals("contra.com"))
                && (path.startsWith("/u/") || path.startsWith("/profile") || path.startsWith("/@"))) {
            return true;
        }
        if ((host.equals("dribbble.com") || host.equals("behance.net")) && segmentCount(path) == 1) {
            return true;
        }
        if (host.equals("stackoverflow.com") && path.startsWith("/users/")) {
            return true;
        }
        if ((host.equals("medium.com") || host.equals("substack.com")) && path.startsWith("/@")) {
            return true;
        }
        if ((host.equals("researchgate.net") || host.endsWith(".researchgate.net"))
                && path.startsWith("/profile/")) {
            return true;
        }
        if (host.equals("scholar.google.com") && query.contains("user=")) {
            return true;
        }
        if (host.equals("toptal.com") && (path.startsWith("/talent") || path.startsWith("/resume")
                || path.startsWith("/freelance-developers"))) {
            return true;
        }
        if (host.equals("reddit.com") && path.startsWith("/user/")) {
            return true;
        }
        if (host.equals("quora.com") && path.startsWith("/profile/")) {
            return true;
        }
        if (host.equals("himalayas.app") && path.startsWith("/@")) {
            return true;
        }
        if ((host.equals("truelancer.com") || host.endsWith(".truelancer.com"))
                && path.startsWith("/freelancer/")) {
            return true;
        }
        if ((host.equals("pangea.app") || host.endsWith(".pangea.app"))
                && path.startsWith("/profile/")) {
            return true;
        }
        // Personal portfolio sites hosted on free app domains.
        if (host.endsWith(".vercel.app") || host.endsWith(".netlify.app") || host.endsWith(".github.io")
                || host.endsWith(".web.app") || host.endsWith(".firebaseapp.com")) {
            return true;
        }
        // Generic handles and profile sections on any site.
        if (path.startsWith("/@")) {
            return true;
        }
        for (String segment : path.split("/")) {
            switch (segment) {
                case "profile", "profiles", "freelancer", "freelancers", "talent", "portfolio",
                     "resume", "cv", "users", "members", "candidates" -> {
                    return true;
                }
                default -> {
                }
            }
        }
        return false;
    }

    private static int segmentCount(String path) {
        int count = 0;
        for (String segment : path.split("/")) {
            if (!segment.isBlank()) {
                count++;
            }
        }
        return count;
    }
}
