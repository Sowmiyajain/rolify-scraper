package com.rolify;

import java.sql.*;
import java.util.List;

public class DatabaseSaver {

    private final String host;
    private final String port;
    private final String dbName;
    private final String user;
    private final String password;

    public DatabaseSaver(String host, String port, String dbName, String user, String password) {
        this.host     = host;
        this.port     = port;
        this.dbName   = dbName;
        this.user     = user;
        this.password = password;
    }

    private Connection getConnection() throws SQLException {
        String url = String.format(
                "jdbc:mysql://%s:%s/%s?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC",
                host, port, dbName);
        return DriverManager.getConnection(url, user, password);
    }

    public void createTableIfNotExists() {
        String sql = "CREATE TABLE IF NOT EXISTS jobs (" +
                "id         INT AUTO_INCREMENT PRIMARY KEY," +
                "date       VARCHAR(100)," +
                "company    VARCHAR(255) NOT NULL," +
                "title      VARCHAR(512) NOT NULL," +
                "location   VARCHAR(255)," +
                "url        VARCHAR(1024) NOT NULL," +
                "source     VARCHAR(50)," +
                "scraped_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP," +
                "UNIQUE KEY unique_job (url(500))" +
                ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4";

        try (Connection conn = getConnection(); Statement stmt = conn.createStatement()) {
            stmt.execute(sql);
            System.out.println("[DB] Table ready.");
        } catch (SQLException e) {
            System.err.println("[DB] Failed to create table: " + e.getMessage());
        }
    }

    public int save(List<Job> jobs) {
        if (jobs.isEmpty()) return 0;
        String sql = "INSERT IGNORE INTO jobs (date, company, title, location, url, source) VALUES (?,?,?,?,?,?)";
        int saved  = 0;

        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            conn.setAutoCommit(false);
            for (Job job : jobs) {
                ps.setString(1, job.getDate());
                ps.setString(2, job.getCompany());
                ps.setString(3, job.getTitle());
                ps.setString(4, job.getLocation());
                ps.setString(5, job.getUrl());
                ps.setString(6, job.getSource());
                ps.addBatch();
            }
            int[] results = ps.executeBatch();
            conn.commit();
            for (int r : results) if (r > 0) saved++;
            System.out.println("[DB] Saved " + saved + " new jobs (" + (jobs.size() - saved) + " duplicates skipped)");
        } catch (SQLException e) {
            System.err.println("[DB] Save failed: " + e.getMessage());
        }
        return saved;
    }

    public void deleteOldJobs(int daysToKeep) {
        String sql = "DELETE FROM jobs WHERE scraped_at < NOW() - INTERVAL ? DAY";
        try (Connection conn = getConnection(); PreparedStatement ps = conn.prepareStatement(sql)) {
            ps.setInt(1, daysToKeep);
            int deleted = ps.executeUpdate();
            System.out.println("[DB] Deleted " + deleted + " jobs older than " + daysToKeep + " days.");
        } catch (SQLException e) {
            System.err.println("[DB] Cleanup failed: " + e.getMessage());
        }
    }
}