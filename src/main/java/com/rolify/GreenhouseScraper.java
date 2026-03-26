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

public class GreenhouseScraper {

    private static final String BASE_URL = "https://boards-api.greenhouse.io/v1/boards/%s/jobs?content=true";

    private static final List<String> DEFAULT_SLUGS = List.of(
            "twilio", "stripe", "airbnb", "notion", "figma", "vercel",
            "datadog", "hashicorp", "cloudflare", "mongodb", "grafana",
            "hubspot", "brex", "gusto", "plaid", "rippling", "lattice",
            "carta", "asana", "dropbox", "zendesk", "gitlab", "okta",
            "segment", "mixpanel", "amplitude", "postman", "render",
            "replit", "supabase", "retool", "linear",
            "anthropic", "cohere", "scale", "labelbox",
            "samsara", "rubrik", "cohesity", "druva", "nutanix",
            "pagerduty", "harness"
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

    private final HttpClient httpClient;
    private final ObjectMapper mapper;
    private final List<String> companySlugs;

    public GreenhouseScraper() {
        this(DEFAULT_SLUGS);
    }

    public GreenhouseScraper(List<String> companySlugs) {
        this.companySlugs = companySlugs;
        this.httpClient   = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10)).build();
        this.mapper       = new ObjectMapper();
    }

    public List<Job> scrape() {
        List<Job> allJobs = new ArrayList<>();
        System.out.println("[Greenhouse] Scraping " + companySlugs.size() + " companies...");

        for (String slug : companySlugs) {
            try {
                List<Job> jobs = scrapeCompany(slug);
                allJobs.addAll(jobs);
                if (!jobs.isEmpty())
                    System.out.println("[Greenhouse] " + slug + " -> " + jobs.size() + " jobs");
                Thread.sleep(300);
            } catch (InterruptedException e) {
                Thread.currentThread().interrupt();
                break;
            } catch (Exception e) {
                System.err.println("[Greenhouse] Failed: " + slug + " - " + e.getMessage());
            }
        }
        System.out.println("[Greenhouse] Done. Total: " + allJobs.size());
        return allJobs;
    }

    private List<Job> scrapeCompany(String slug) throws Exception {
        String url = String.format(BASE_URL, slug);
        HttpRequest req = HttpRequest.newBuilder()
                .uri(URI.create(url))
                .header("User-Agent", "Mozilla/5.0 Rolify/1.0")
                .header("Accept", "application/json")
                .timeout(Duration.ofSeconds(10))
                .GET().build();

        HttpResponse<String> res = httpClient.send(req, HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) return List.of();

        JsonNode root     = mapper.readTree(res.body());
        JsonNode jobsNode = root.path("jobs");
        if (!jobsNode.isArray()) return List.of();

        String companyName = root.path("meta").path("name").asText(slug);
        List<Job> jobs = new ArrayList<>();

        for (JsonNode job : jobsNode) {
            String title    = job.path("title").asText("").trim();
            String location = job.path("location").path("name").asText("Remote").trim();
            String applyUrl = job.path("absolute_url").asText("");
            String date     = job.path("updated_at").asText(job.path("created_at").asText("Recent"));

            StringBuilder depts = new StringBuilder();
            JsonNode deptsNode  = job.path("departments");
            if (deptsNode.isArray())
                for (JsonNode dept : deptsNode)
                    depts.append(dept.path("name").asText("")).append(" ");

            if (!isTechJob(title, depts.toString())) continue;
            if (LOCATION_FILTER != null && !location.toLowerCase().contains(LOCATION_FILTER)) continue;

            jobs.add(new Job(date, companyName, title, location, applyUrl, "greenhouse"));
        }
        return jobs;
    }

    private boolean isTechJob(String title, String dept) {
        String text = (title + " " + dept).toLowerCase();
        return TECH_KEYWORDS.stream().anyMatch(text::contains);
    }
}