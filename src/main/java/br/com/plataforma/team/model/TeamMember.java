package br.com.plataforma.team.model;

import java.time.LocalDateTime;

public class TeamMember {

    private int teamId;
    private int employeeId;
    private LocalDateTime joinedAt;

    public TeamMember(
            int teamId,
            int employeeId,
            LocalDateTime joinedAt
    ) {
        this.teamId = teamId;
        this.employeeId = employeeId;
        this.joinedAt = joinedAt;
    }

    public TeamMember(int teamId, int employeeId) {
        this.teamId = teamId;
        this.employeeId = employeeId;
    }

    public int getTeamId() {
        return teamId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public LocalDateTime getJoinedAt() {
        return joinedAt;
    }

    public void setTeamId(int teamId) {
        this.teamId = teamId;
    }

    public void setEmployeeId(int employeeId) {
        this.employeeId = employeeId;
    }

    public void setJoinedAt(LocalDateTime joinedAt) {
        this.joinedAt = joinedAt;
    }
}
