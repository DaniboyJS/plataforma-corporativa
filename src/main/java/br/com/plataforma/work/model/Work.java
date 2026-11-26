package br.com.plataforma.work.model;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class Work {

    public enum Status {
        PLANEJADO,
        EM_ANDAMENTO,
        CONCLUIDO,
        CANCELADO
    }

    private int id;
    private String title;
    private String description;
    private int teamId;
    private int createdByEmployeeId;
    private Status status;
    private LocalDate startDate;
    private LocalDate deadline;
    private LocalDateTime createdAt;
    private LocalDateTime updatedAt;

    public Work(
            int id,
            String title,
            String description,
            int teamId,
            int createdByEmployeeId,
            Status status,
            LocalDate startDate,
            LocalDate deadline,
            LocalDateTime createdAt,
            LocalDateTime updatedAt
    ) {
        this.id = id;
        this.title = title;
        this.description = description;
        this.teamId = teamId;
        this.createdByEmployeeId = createdByEmployeeId;
        this.status = status;
        this.startDate = startDate;
        this.deadline = deadline;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
    }

    public Work(
            String title,
            String description,
            int teamId,
            int createdByEmployeeId,
            LocalDate startDate,
            LocalDate deadline
    ) {
        this.title = title;
        this.description = description;
        this.teamId = teamId;
        this.createdByEmployeeId = createdByEmployeeId;
        this.status = Status.PLANEJADO;
        this.startDate = startDate;
        this.deadline = deadline;
    }

    public int getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public int getTeamId() {
        return teamId;
    }

    public int getCreatedByEmployeeId() {
        return createdByEmployeeId;
    }

    public Status getStatus() {
        return status;
    }

    public LocalDate getStartDate() {
        return startDate;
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

    public void setTitle(String title) {
        this.title = title;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setTeamId(int teamId) {
        this.teamId = teamId;
    }

    public void setCreatedByEmployeeId(int createdByEmployeeId) {
        this.createdByEmployeeId = createdByEmployeeId;
    }

    public void setStatus(Status status) {
        this.status = status;
    }

    public void setStartDate(LocalDate startDate) {
        this.startDate = startDate;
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
