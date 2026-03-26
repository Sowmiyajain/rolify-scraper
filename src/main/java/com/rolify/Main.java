package com.rolify;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public class Main {

    public static void main(String[] args) {

        String dbHost   = env("DB_HOST",  "localhost");
        String dbPort   = env("DB_PORT",  "3306");
        String dbName   = env("DB_NAME",  "rolify");
        String dbUser   = env("DB_USER",  "root");
        String dbPass   = env("DB_PASS",  "password");
        String csvDir   = env("CSV_DIR",  "./output");
        boolean saveDb  = Boolean.parseBoolean(env("SAVE_DB",  "true"));
        boolean saveCsv = Boolean.parseBoolean(env("SAVE_CSV", "true"));

        System.out.println("=========================================");
        System.out.println("       Rolify Job Scraper Starting       ");
        System.out.println("=========================================");

        List<Job> allJobs = new ArrayList<>();

        // ── Workable ──
        try {
            allJobs.addAll(new WorkableScraper().scrape());
        } catch (Exception e) {
            System.err.println("[Main] Workable error: " + e.getMessage());
        }

        // ── Greenhouse ──
        try {
            allJobs.addAll(new GreenhouseScraper().scrape());
        } catch (Exception e) {
            System.err.println("[Main] Greenhouse error: " + e.getMessage());
        }

        // ── Lever ──
        try {
            allJobs.addAll(new LeverScraper().scrape());
        } catch (Exception e) {
            System.err.println("[Main] Lever error: " + e.getMessage());
        }

        // ── Deduplicate by URL ──
        List<Job> unique = deduplicate(allJobs);

        System.out.println("\n-----------------------------------------");
        System.out.println("Total unique tech jobs: " + unique.size());
        System.out.println("  Workable:   " + countSource(unique, "workable"));
        System.out.println("  Greenhouse: " + countSource(unique, "greenhouse"));
        System.out.println("  Lever:      " + countSource(unique, "lever"));
        System.out.println("-----------------------------------------\n");

        // ── Save to MySQL ──
        if (saveDb && !unique.isEmpty()) {
            DatabaseSaver db = new DatabaseSaver(dbHost, dbPort, dbName, dbUser, dbPass);
            db.createTableIfNotExists();
            db.save(unique);
            db.deleteOldJobs(3);
        }

        // ── Export CSV ──
        if (saveCsv && !unique.isEmpty()) {
            new CsvExporter(csvDir).export(unique);
        }

        System.out.println("Rolify scrape complete.");
    }

    private static List<Job> deduplicate(List<Job> jobs) {
        List<Job> unique = new ArrayList<>();
        Set<String> seen = new HashSet<>();
        for (Job job : jobs) {
            if (seen.add(job.getUrl().trim().toLowerCase()))
                unique.add(job);
        }
        return unique;
    }

    private static long countSource(List<Job> jobs, String source) {
        return jobs.stream().filter(j -> source.equals(j.getSource())).count();
    }

    private static String env(String key, String defaultValue) {
        String val = System.getenv(key);
        return (val != null && !val.isBlank()) ? val : defaultValue;
    }
}