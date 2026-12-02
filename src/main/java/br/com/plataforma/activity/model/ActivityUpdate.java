package br.com.plataforma.activity.model;

import java.time.LocalDateTime;

/**
 * Registro imutável do histórico de uma atividade.
 * ATUALIZACAO representa uma publicação do funcionário/gestor.
 * STATUS representa uma mudança de status registrada pelo sistema.
 */
public class ActivityUpdate {

    public enum Type {
        ATUALIZACAO,
        STATUS
    }

    private final int id;
    private final int activityId;
    private final int employeeId;
    private final Type type;
    private final String title;
    private final String description;
    private final Activity.Status previousStatus;
    private final Activity.Status newStatus;
    private final LocalDateTime createdAt;

    public ActivityUpdate(
            int id,
            int activityId,
            int employeeId,
            Type type,
            String title,
            String description,
            Activity.Status previousStatus,
            Activity.Status newStatus,
            LocalDateTime createdAt
    ) {
        this.id = id;
        this.activityId = activityId;
        this.employeeId = employeeId;
        this.type = type;
        this.title = title;
        this.description = description;
        this.previousStatus = previousStatus;
        this.newStatus = newStatus;
        this.createdAt = createdAt;
    }

    public int getId() {
        return id;
    }

    public int getActivityId() {
        return activityId;
    }

    public int getEmployeeId() {
        return employeeId;
    }

    public Type getType() {
        return type;
    }

    public String getTitle() {
        return title;
    }

    public String getDescription() {
        return description;
    }

    public Activity.Status getPreviousStatus() {
        return previousStatus;
    }

    public Activity.Status getNewStatus() {
        return newStatus;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
