package com.rolify;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;

public class WorkableScraper {

    private static final String BASE_URL = "https://apply.workable.com/api/v1/widget/accounts/%s/jobs";

    private static final List<String> DEFAULT_SLUGS = List.of(
            "apna", "mercari-india", "allucent", "reveal-health-tech",
            "swiggy", "zepto", "meesho", "razorpay",
            "phonepe", "groww", "browserstack", "postman",
            "freshworks", "chargebee", "hasura",
            "smallcase", "jupiter-money", "slice",
            "leadsquared", "darwinbox", "springworks", "keka",
            "capillary", "mindtickle", "highradius", "sigmoid",
            "urban-company", "rapido"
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

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final List<String> companySlugs;

    public WorkableScraper() {
        this(DEFAULT_SLUGS);
    }

    public WorkableScraper(List<String> companySlugs) {
        this.companySlugs = companySlugs;
        this.httpClient   = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.mapper       = new ObjectMapper();
    }

    public List<Job> scrape() {
        List<Job> allJobs = new ArrayList<>();
        System.out.println("[Workable] Scraping " + companySlugs.size() + " companies...");

        for (String slug : companySlugs) {
            try {
                List<Job> jobs = scrapeCompany(slug);
                allJobs.addAll(jobs);
                if (!jobs.isEmpty())
                    System.out.println("[Workable] " + slug + " -> " + jobs.size() + " jobs");
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println("[Workable] Failed: " + slug + " - " + e.getMessage());
            }
        }
        System.out.println("[Workable] Done. Total: " + allJobs.size());
        return allJobs;
    }

    private List<Job> scrapeCompany(String slug) throws Exception {
        String url = String.format(BASE_URL, slug);

        // Workable widget API requires POST with JSON body
        String body = "{\"query\":\"\",\"location\":\"\",\"department\":\"\",\"worktype\":\"\",\"remote\":false}";

        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 Chrome/120.0.0.0 Safari/537.36")
                .header("Accept", "application/json")
                .header("Content-Type", "application/json")
                .header("Referer", "https://apply.workable.com/")
                .header("Origin", "https://apply.workable.com")
                .timeout(Duration.ofSeconds(15))
                .POST(HttpRequest.BodyPublishers.ofString(body))
                .build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) return List.of();

        JsonNode root    = mapper.readTree(res.body());
        JsonNode results = root.path("results");
        if (!results.isArray()) return List.of();

        String accountName = root.path("account_name").asText(slug);
        List<Job> jobs = new ArrayList<>();

        for (JsonNode job : results) {
            String title     = job.path("title").asText("").trim();
            String location  = job.path("location").asText("India").trim();
            String shortcode = job.path("shortcode").asText("");
            String date      = job.path("published_on").asText(job.path("created_at").asText("Recent"));
            String dept      = job.path("department").asText("");

            if (!isTechJob(title, dept)) continue;

            String applyUrl = String.format("https://apply.workable.com/%s/j/%s", slug, shortcode);
            jobs.add(new Job(date, accountName, title, location, applyUrl, "workable"));
        }
        return jobs;
    }

    private boolean isTechJob(String title, String dept) {
        String text = (title + " " + dept).toLowerCase();
        return TECH_KEYWORDS.stream().anyMatch(text::contains);
    }
}