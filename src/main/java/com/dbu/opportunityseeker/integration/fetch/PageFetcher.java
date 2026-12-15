package com.dbu.opportunityseeker.integration.fetch;

import com.dbu.opportunityseeker.config.AppProperties;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.nodes.Element;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.io.InputStream;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.Locale;

/**
 * Retrieves accessible page content within a timeout and a size limit (SRS 6.1 step 5).
 * Pages that block access, time out or return non-HTML are reported as inaccessible instead of failing
 * the whole search (FR-07, SRS 6.2).
 */
@Component
public class PageFetcher {

    private static final Logger log = LoggerFactory.getLogger(PageFetcher.class);

    private final AppProperties properties;
    private final HttpClient httpClient;

    public PageFetcher(AppProperties properties) {
        this.properties = properties;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .followRedirects(HttpClient.Redirect.NORMAL)
                .build();
    }

    public FetchedPage fetch(String url) {
        if (url == null || url.isBlank()) {
            return FetchedPage.unavailable(url, "No URL was supplied.");
        }
        AppProperties.Fetch config = properties.fetch();
        HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                .timeout(Duration.ofSeconds(config.timeoutSeconds()))
                .header("User-Agent", config.userAgent())
                .header("Accept", "text/html,application/xhtml+xml")
                .header("Accept-Language", "en")
                .GET()
                .build();
        try {
            HttpResponse<InputStream> response =
                    httpClient.send(request, HttpResponse.BodyHandlers.ofInputStream());
            if (response.statusCode() == 403 || response.statusCode() == 401 || response.statusCode() == 429) {
                return FetchedPage.unavailable(url, "The page refused automated access (status " + response.statusCode() + ").");
            }
            if (response.statusCode() >= 400) {
                return FetchedPage.unavailable(url, "The page returned status " + response.statusCode() + ".");
            }
            String contentType = response.headers().firstValue("content-type").orElse("").toLowerCase(Locale.ROOT);
            if (!contentType.isBlank() && !contentType.contains("html")) {
                return FetchedPage.unavailable(url, "The page is not HTML.");
            }
            String html = readLimited(response.body(), config.maxBytes());
            if (html.isBlank()) {
                return FetchedPage.unavailable(url, "The page had no readable content.");
            }
            Document document = Jsoup.parse(html, url);
            document.select("script, style, noscript, nav, footer, header, form").remove();
            String title = document.title();
            String text = document.body() != null ? document.body().text() : document.text();
            String metaDescription = metaContent(document, "description");
            String combined = text + (metaDescription.isBlank() ? "" : "\n" + metaDescription);
            return new FetchedPage(url, true, title.isBlank() ? null : title,
                    combined.length() > properties.ai().maxInputChars()
                            ? combined.substring(0, properties.ai().maxInputChars())
                            : combined,
                    null);
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return FetchedPage.unavailable(url, "The request was interrupted.");
        } catch (Exception exception) {
            log.debug("Page retrieval failed for {}: {}", url, exception.getMessage());
            return FetchedPage.unavailable(url, "The page could not be retrieved.");
        }
    }

    private String readLimited(InputStream inputStream, long maxBytes) throws Exception {
        try (InputStream stream = inputStream; ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[8192];
            long total = 0;
            int read;
            while ((read = stream.read(buffer)) != -1) {
                long permitted = Math.min(read, maxBytes - total);
                if (permitted > 0) {
                    output.write(buffer, 0, (int) permitted);
                    total += permitted;
                }
                if (total >= maxBytes) {
                    break;
                }
            }
            return output.toString(StandardCharsets.UTF_8);
        }
    }

    private String metaContent(Document document, String name) {
        Element element = document.selectFirst("meta[name=" + name + "]");
        return element == null ? "" : element.attr("content").trim();
    }
}
