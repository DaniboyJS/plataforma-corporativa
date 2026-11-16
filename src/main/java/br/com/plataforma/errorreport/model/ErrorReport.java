package br.com.plataforma.errorreport.model;

import java.time.LocalDateTime;

public class ErrorReport {

    private final int id;
    private final String reporterName;
    private final String reporterEmail;
    private final String description;
    private final LocalDateTime createdAt;

    public ErrorReport(
            int id,
            String reporterName,
            String reporterEmail,
            String description,
            LocalDateTime createdAt) {

        this.id = id;
        this.reporterName = reporterName;
        this.reporterEmail = reporterEmail;
        this.description = description;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public String getReporterName() {
        return reporterName;
    }

    public String getReporterEmail() {
        return reporterEmail;
    }

    public String getDescription() {
        return description;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
