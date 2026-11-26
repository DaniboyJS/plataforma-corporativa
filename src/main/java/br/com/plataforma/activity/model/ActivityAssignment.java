
package br.com.plataforma.activity.model;

import java.time.LocalDateTime;

public class ActivityAssignment {

    private int activityId;
    private int employeeId;
    private LocalDateTime assignedAt;

    public ActivityAssignment(
            int activityId,
            int employeeId,
            LocalDateTime assignedAt
    ) {
        this.activityId = activityId;
        this.employeeId = employeeId;
        this.assignedAt = assignedAt;
    }

    public ActivityAssignment(
            int activityId,
            int employeeId
    ) {
        this.activityId = activityId;
        this.employeeId = employeeId;
    }

    public int getActivityId() {
        return activityId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public LocalDateTime getAssignedAt() {
        return assignedAt;
    }

    public void setActivityId(int activityId) {
        this.activityId = activityId;
    }

    public void setEmployeeId(int employeeId) {
        this.employeeId = employeeId;
    }

    public void setAssignedAt(LocalDateTime assignedAt) {
        this.assignedAt = assignedAt;
    }
}
