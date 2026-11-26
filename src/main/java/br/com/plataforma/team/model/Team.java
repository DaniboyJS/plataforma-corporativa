package br.com.plataforma.team.model;

import java.time.LocalDateTime;

public class Team {

    private int id;
    private String name;
    private String description;
    private int managerEmployeeId;
    private LocalDateTime createdAt;

    public Team(
            int id,
            String name,
            String description,
            int managerEmployeeId,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.name = name;
        this.description = description;
        this.managerEmployeeId = managerEmployeeId;
        this.createdAt = createdAt;
    }

    public Team(
            String name,
            String description,
            int managerEmployeeId
    ) {
        this.name = name;
        this.description = description;
        this.managerEmployeeId = managerEmployeeId;
    }

    public int getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public String getDescription() {
        return description;
    }

    public int getManagerEmployeeId() {
        return managerEmployeeId;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setId(int id) {
        this.id = id;
    }

    public void setName(String name) {
        this.name = name;
    }

    public void setDescription(String description) {
        this.description = description;
    }

    public void setManagerEmployeeId(int managerEmployeeId) {
        this.managerEmployeeId = managerEmployeeId;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }
}
