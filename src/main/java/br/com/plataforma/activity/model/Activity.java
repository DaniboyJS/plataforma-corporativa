
package br.com.plataforma.activity.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Activity {

    public enum Status {
        PENDENTE,
        EM_ANDAMENTO,
        CONCLUIDA,
        CANCELADA
    }

    private int id;
    private int workId;
    private String title;
    private String description;
    private Status status;
    private LocalDate deadline;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Activity(
            int id,
            int workId,
            String title,
            String description,
            Status status,
            LocalDate deadline,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.workId = workId;
        this.title = title;
        this.description = description;
        this.status = status;
        this.deadline = deadline;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Activity(
            int workId,
            String title,
            String description,
            LocalDate deadline
    ) {
        this.workId = workId;
        this.title = title;
        this.description = description;
        this.status = Status.PENDENTE;
        this.deadline = deadline;
    }

    public int getId() {
        return id;
    }

    public int getWorkId() {
        return workId;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDate getDeadline() {
        return deadline;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setWorkId(int workId) {
        this.workId = workId;
    }

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setDeadline(LocalDate deadline) {
        this.deadline = deadline;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public void setUpdatedAt(LocalDateTime updatedAt) {
        this.updatedAt = updatedAt;
    }
}
