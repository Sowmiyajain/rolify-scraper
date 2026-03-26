package com.rolify;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.time.Instant;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class LeverScraper {

    private static final String BASE_URL = "https://api.lever.co/v0/postings/%s?mode=json";

    private static final List<String> DEFAULT_SLUGS = List.of(
            "jobgether", "pattern", "netflix", "reddit", "lyft",
            "coinbase", "robinhood", "chime", "nerdwallet", "acorns",
            "doordash", "instacart", "blend", "sendbird", "getstream",
            "clickhouse", "temporal", "stytch", "clerk", "resend",
            "livekit", "pusher", "ably", "convex", "tinybird",
            "cockroachdb", "wealthfront", "betterment",
            "monzo", "revolut", "wise", "remitly"
    );

    private static final List<String> TECH_KEYWORDS = List.of(
            "engineer", "developer", "dev", "software", "frontend", "backend",
            "fullstack", "full stack", "full-stack", "ios", "android", "mobile",
            "web", "api", "devops", "sre", "platform", "infrastructure", "cloud",
            "data", "ml", "ai", "machine learning", "deep learning", "nlp", "llm",
            "product manager", "designer", "ux", "ui", "security", "cyber",
            "qa", "test", "automation", "architect", "cto", "technical",
            "tech lead", "staff", "principal", "database", "dba", "analytics",
            "python", "java", "golang", "rust", "typescript", "javascript",
            "node", "react", "vue", "angular", "kubernetes", "docker",
            "terraform", "aws", "gcp", "azure", "site reliability", "systems",
            "embedded", "firmware", "technical writer", "technical program"
    );

    // Change to null to get all locations worldwide
    private static final String LOCATION_FILTER = "india";

    private static final DateTimeFormatter DATE_FMT =
            DateTimeFormatter.ofPattern("MMM dd, yyyy").withZone(ZoneId.systemDefault());

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final List<String> companySlugs;

    public LeverScraper() {
        this(DEFAULT_SLUGS);
    }

    public LeverScraper(List<String> companySlugs) {
        this.companySlugs = companySlugs;
        this.httpClient   = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.mapper       = new ObjectMapper();
    }

    public List<Job> scrape() {
        List<Job> allJobs = new ArrayList<>();
        System.out.println("[Lever] Scraping " + companySlugs.size() + " companies...");

        for (String slug : companySlugs) {
            try {
                List<Job> jobs = scrapeCompany(slug);
                allJobs.addAll(jobs);
                if (!jobs.isEmpty())
                    System.out.println("[Lever] " + slug + " -> " + jobs.size() + " jobs");
                Thread.sleep(600);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println("[Lever] Failed: " + slug + " - " + e.getMessage());
            }
        }
        System.out.println("[Lever] Done. Total: " + allJobs.size());
        return allJobs;
    }

    private List<Job> scrapeCompany(String slug) throws Exception {
        String url = String.format(BASE_URL, slug);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "application/json, text/plain, */*")
                .header("Accept-Language", "en-US,en;q=0.9")
                .header("Referer", "https://jobs.lever.co/")
                .timeout(Duration.ofSeconds(20))
                .GET().build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) return List.of();

        JsonNode root = mapper.readTree(res.body());
        if (!root.isArray()) return List.of();

        List<Job> jobs = new ArrayList<>();

        for (JsonNode job : root) {
            String title    = job.path("text").asText("").trim();
            String applyUrl = job.path("hostedUrl").asText(job.path("applyUrl").asText(""));

            long createdAtMs = job.path("createdAt").asLong(0);
            String date      = createdAtMs > 0
                    ? DATE_FMT.format(Instant.ofEpochMilli(createdAtMs))
                    : "Recent";

            JsonNode cats   = job.path("categories");
            String location = cats.path("location").asText(
                    job.path("workplaceType").asText("Remote")).trim();
            String team     = cats.path("team").asText("");
            String dept     = cats.path("department").asText("");

            if (!isTechJob(title, team + " " + dept)) continue;
            if (LOCATION_FILTER != null && !location.toLowerCase().contains(LOCATION_FILTER)) continue;

            String companyName = slug.substring(0, 1).toUpperCase() + slug.substring(1);
            jobs.add(new Job(date, companyName, title, location, applyUrl, "lever"));
        }
        return jobs;
    }

    private boolean isTechJob(String title, String dept) {
        String text = (title + " " + dept).toLowerCase();
        return TECH_KEYWORDS.stream().anyMatch(text::contains);
    }
}