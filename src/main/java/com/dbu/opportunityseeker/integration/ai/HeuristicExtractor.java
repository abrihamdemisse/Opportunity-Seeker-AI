package com.dbu.opportunityseeker.integration.ai;

import org.springframework.stereotype.Component;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Deterministic fallback used when no AI provider is configured or the AI call fails.
 * It only copies text that is visible on the page, so the result is marked PARTIAL and needs review.
 */
@Component
public class HeuristicExtractor implements ExtractionClient {

    private static final Pattern ISO_DATE = Pattern.compile("\\b(\\d{4}-\\d{2}-\\d{2})\\b");
    private static final Pattern TEXT_DATE = Pattern.compile(
            "(?i)(?:deadline|apply by|closing date|closes|due)[^0-9]{0,24}"
                    + "(\\d{1,2}\\s+(?:january|february|march|april|may|june|july|august|september|october|november|december)\\s+\\d{4})");
    private static final Pattern HOURS = Pattern.compile("(?i)(\\d{1,2})\\s*(?:hours?|hrs?)(?:\\s*(?:per|/|a)\\s*week)");
    private static final DateTimeFormatter TEXT_DATE_FORMAT = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public String providerName() {
        return "heuristic";
    }

    @Override
    public ExtractedOpportunity extract(String pageTitle, String url, String pageText) {
        String text = pageText == null ? "" : pageText;
        String lower = text.toLowerCase(Locale.ROOT);
        String title = cleanTitle(pageTitle);
        List<String> skills = extractSkills(text);
        List<String> requirements = extractRequirements(text);
        return new ExtractedOpportunity(
                title,
                null,
                guessType(lower),
                firstCharacters(text, 1500),
                requirements,
                List.of(),
                skills,
                null,
                null,
                null,
                null,
                null,
                guessMode(lower),
                findDeadline(text),
                null,
                findWeeklyHours(text),
                null);
    }

    private String cleanTitle(String pageTitle) {
        if (pageTitle == null || pageTitle.isBlank()) {
            return null;
        }
        String cleaned = pageTitle.trim();
        int separator = cleaned.indexOf(" | ");
        if (separator < 8) {
            separator = cleaned.indexOf(" - ");
        }
        return separator > 8 ? cleaned.substring(0, separator).trim() : cleaned;
    }

    private String guessType(String lower) {
        if (lower.contains("internship") || lower.contains("intern position")) {
            return "INTERNSHIP";
        }
        if (lower.contains("scholarship")) {
            return "SCHOLARSHIP";
        }
        if (lower.contains("fellowship")) {
            return "FELLOWSHIP";
        }
        if (lower.contains("hackathon")) {
            return "HACKATHON";
        }
        if (lower.contains("competition") || lower.contains("contest")) {
            return "COMPETITION";
        }
        if (lower.contains("training") || lower.contains("bootcamp") || lower.contains("course")) {
            return "TRAINING";
        }
        if (lower.contains("grant") || lower.contains("funding call")) {
            return "GRANT";
        }
        if (lower.contains("partnership") || lower.contains("collaboration call")) {
            return "PARTNERSHIP";
        }
        if (lower.contains("event") || lower.contains("conference") || lower.contains("summit")) {
            return "EVENT";
        }
        if (lower.contains("volunteer")) {
            return "VOLUNTEER";
        }
        if (lower.contains("research assistant") || lower.contains("phd position")) {
            return "RESEARCH";
        }
        if (lower.contains("job") || lower.contains("vacancy") || lower.contains("we are hiring")) {
            return "JOB";
        }
        return "OTHER";
    }

    private String guessMode(String lower) {
        if (lower.contains("fully remote") || lower.contains("remote position") || lower.contains("work from home")) {
            return "REMOTE";
        }
        if (lower.contains("hybrid")) {
            return "HYBRID";
        }
        if (lower.contains("on-site") || lower.contains("onsite") || lower.contains("in person")) {
            return "ONSITE";
        }
        return null;
    }

    private String findDeadline(String text) {
        Matcher textDate = TEXT_DATE.matcher(text);
        if (textDate.find()) {
            try {
                LocalDate date = LocalDate.parse(textDate.group(1), TEXT_DATE_FORMAT);
                return date.toString();
            } catch (DateTimeParseException ignored) {
                // fall through to ISO search
            }
        }
        Matcher iso = ISO_DATE.matcher(text);
        if (iso.find()) {
            return iso.group(1);
        }
        return null;
    }

    private Integer findWeeklyHours(String text) {
        Matcher matcher = HOURS.matcher(text);
        if (matcher.find()) {
            int hours = Integer.parseInt(matcher.group(1));
            return hours >= 0 && hours <= 80 ? hours : null;
        }
        return null;
    }

    private String firstCharacters(String text, int max) {
        String collapsed = text.replaceAll("\\s+", " ").trim();
        if (collapsed.isEmpty()) {
            return null;
        }
        return collapsed.length() > max ? collapsed.substring(0, max).trim() + "…" : collapsed;
    }

    private static final List<String> SKILL_VOCABULARY = List.of(
            "Java", "Python", "JavaScript", "TypeScript", "C", "C++", "C#", "Go", "Rust", "Kotlin", "Swift",
            "PHP", "Ruby", "Scala", "R", "SQL", "HTML", "CSS", "Bash", "PowerShell",
            "Spring", "Spring Boot", "React", "Angular", "Vue", "Node.js", "Django", "Flask", "Laravel",
            ".NET", "Express", "Next.js", "Tailwind", "Bootstrap",
            "Git", "Docker", "Kubernetes", "AWS", "Azure", "GCP", "PostgreSQL", "MySQL", "MongoDB",
            "Redis", "Kafka", "Jenkins", "Maven", "Gradle", "Linux", "REST", "GraphQL", "API", "JUnit",
            "Selenium", "Figma", "Excel", "Power BI", "Tableau", "Jira", "Agile", "Scrum",
            "Communication", "Leadership", "Teamwork", "Problem solving", "Analytical", "Writing");

    private List<String> extractSkills(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String lower = text.toLowerCase(Locale.ROOT);
        List<String> found = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String skill : SKILL_VOCABULARY) {
            String token = skill.toLowerCase(Locale.ROOT);
            if (containsWord(lower, token) && seen.add(token)) {
                found.add(skill);
            }
        }
        // Also capture a "Skills:" section list up to the next heading.
        Matcher section = Pattern.compile("(?is)skills?\\s*[:\\-]?\\s*(.{0,400})").matcher(text);
        if (section.find()) {
            String chunk = section.group(1);
            for (String part : chunk.split("[,;\n•-]+")) {
                String candidate = part.trim();
                if (candidate.length() >= 2 && candidate.length() <= 40
                        && !candidate.toLowerCase(Locale.ROOT).contains("http")
                        && candidate.split("\\s+").length <= 3) {
                    String key = candidate.toLowerCase(Locale.ROOT);
                    if (seen.add(key)) {
                        found.add(candidate);
                    }
                }
            }
        }
        return found.stream().limit(20).toList();
    }

    private boolean containsWord(String haystack, String needle) {
        int index = haystack.indexOf(needle);
        while (index >= 0) {
            boolean leftOk = index == 0 || !Character.isLetterOrDigit(haystack.charAt(index - 1));
            int end = index + needle.length();
            boolean rightOk = end == haystack.length() || !Character.isLetterOrDigit(haystack.charAt(end));
            if (leftOk && rightOk) {
                return true;
            }
            index = haystack.indexOf(needle, index + 1);
        }
        return false;
    }

    private List<String> extractRequirements(String text) {
        if (text == null || text.isBlank()) {
            return List.of();
        }
        String[] sentences = text.split("(?<=[.!?])\\s+");
        List<String> result = new ArrayList<>();
        Set<String> seen = new LinkedHashSet<>();
        for (String sentence : sentences) {
            String cleaned = sentence.replaceAll("\\s+", " ").trim();
            if (cleaned.length() < 12 || cleaned.length() > 240) {
                continue;
            }
            String lower = cleaned.toLowerCase(Locale.ROOT);
            if (lower.contains("must") || lower.contains("required") || lower.contains("requirement")
                    || lower.contains("should") || lower.contains("need") || lower.contains("eligible")
                    || lower.contains("qualification") || lower.contains("degree") || lower.contains("experience")
                    || lower.contains("hours") || lower.contains("location") || lower.contains("language")
                    || lower.contains("fluent") || lower.contains("citizen")) {
                if (seen.add(cleaned.toLowerCase(Locale.ROOT))) {
                    result.add(cleaned);
                }
            }
            if (result.size() >= 15) {
                break;
            }
        }
        return result;
    }
}
