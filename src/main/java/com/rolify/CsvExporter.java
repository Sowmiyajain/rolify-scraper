package com.rolify;

import java.io.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class CsvExporter {

    private final String outputDir;
    private static final DateTimeFormatter FILE_FMT = DateTimeFormatter.ofPattern("MMMdd_yyyy");

    public CsvExporter(String outputDir) {
        this.outputDir = outputDir;
    }

    public String export(List<Job> jobs) {
        if (jobs.isEmpty()) {
            System.out.println("[CSV] No jobs to export.");
            return null;
        }

        new File(outputDir).mkdirs();

        String timestamp = LocalDateTime.now().format(FILE_FMT);
        String filePath  = outputDir + File.separator + "Rolify_Jobs_" + timestamp + ".csv";

        try (BufferedWriter writer = new BufferedWriter(new FileWriter(filePath))) {
            writer.write("Date,Company,Title,Location,URL");
            writer.newLine();
            for (Job job : jobs) {
                writer.write(row(job.getDate(), job.getCompany(), job.getTitle(), job.getLocation(), job.getUrl()));
                writer.newLine();
            }
            System.out.println("[CSV] Exported " + jobs.size() + " jobs -> " + filePath);
            return filePath;
        } catch (IOException e) {
            System.err.println("[CSV] Export failed: " + e.getMessage());
            return null;
        }
    }

    private String field(String value) {
        if (value == null) return "\"\"";
        return "\"" + value.replace("\"", "\"\"") + "\"";
    }

    private String row(String... fields) {
        StringBuilder sb = new StringBuilder();
        for (int i = 0; i < fields.length; i++) {
            if (i > 0) sb.append(",");
            sb.append(field(fields[i]));
        }
        return sb.toString();
    }
}