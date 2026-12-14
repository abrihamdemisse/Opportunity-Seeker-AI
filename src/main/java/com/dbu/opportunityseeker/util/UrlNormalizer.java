package com.dbu.opportunityseeker.util;

import java.net.URI;
import java.net.URISyntaxException;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/**
 * Produces a canonical form for a source URL so the same page is stored once (FR-12).
 * Tracking parameters and fragments are removed; an insecure http scheme is kept intact
 * for storage but treated as the same resource as https.
 */
public final class UrlNormalizer {

    private static final List<String> TRACKING_PREFIXES = List.of(
            "utm_", "gclid", "fbclid", "mc_cid", "mc_eid", "ref", "source", "campaign");

    private UrlNormalizer() {
    }

    public static String canonicalize(String rawUrl) {
        if (rawUrl == null || rawUrl.isBlank()) {
            return null;
        }
        String candidate = rawUrl.trim();
        if (candidate.startsWith("www.")) {
            candidate = "https://" + candidate;
        }
        try {
            URI uri = new URI(candidate);
            String scheme = uri.getScheme() == null ? "https" : uri.getScheme().toLowerCase(Locale.ROOT);
            if (!scheme.equals("http") && !scheme.equals("https")) {
                return null;
            }
            String host = uri.getHost();
            if (host == null || host.isBlank()) {
                return null;
            }
            host = host.toLowerCase(Locale.ROOT);
            if (host.startsWith("www.")) {
                host = host.substring(4);
            }
            String path = uri.getPath() == null || uri.getPath().isBlank() ? "/" : uri.getPath();
            if (path.length() > 1 && path.endsWith("/")) {
                path = path.substring(0, path.length() - 1);
            }
            String query = filterQuery(uri.getRawQuery());
            StringBuilder builder = new StringBuilder("https://").append(host).append(path);
            if (query != null) {
                builder.append('?').append(query);
            }
            return builder.toString();
        } catch (URISyntaxException exception) {
            return null;
        }
    }

    public static boolean isHttpUrl(String rawUrl) {
        if (rawUrl == null) {
            return false;
        }
        String candidate = rawUrl.trim().toLowerCase(Locale.ROOT);
        return candidate.startsWith("https://") || candidate.startsWith("http://");
    }

    private static String filterQuery(String rawQuery) {
        if (rawQuery == null || rawQuery.isBlank()) {
            return null;
        }
        String filtered = Arrays.stream(rawQuery.split("&"))
                .filter(part -> !part.isBlank())
                .filter(part -> {
                    String key = part.split("=", 2)[0].toLowerCase(Locale.ROOT);
                    return TRACKING_PREFIXES.stream().noneMatch(key::startsWith)
                            && !key.equals("ref_src") && !key.equals("ref_url");
                })
                .sorted()
                .reduce((left, right) -> left + "&" + right)
                .orElse("");
        return filtered.isBlank() ? null : filtered;
    }

    /** Host used for duplicate detection and provider attribution. */
    public static String hostOf(String rawUrl) {
        try {
            String host = new URI(rawUrl.trim()).getHost();
            return host == null ? null : host.toLowerCase(Locale.ROOT);
        } catch (URISyntaxException | NullPointerException exception) {
            return null;
        }
    }
}
