package br.com.plataforma.activity.service;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.model.ActivityAssignment;
import br.com.plataforma.activity.repository.ActivityRepository;
import br.com.plataforma.activity.repository.ActivityUpdateRepository;
import br.com.plataforma.activity.model.ActivityUpdate;
import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.service.TeamService;
import br.com.plataforma.work.model.Work;
import br.com.plataforma.work.service.WorkService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;

public class ActivityService {

    private final ActivityRepository activityRepository;
    private final ActivityUpdateRepository activityUpdateRepository;
    private final WorkService workService;
    private final TeamService teamService;
    private final EmployeeService employeeService;

    public ActivityService(
            ActivityRepository activityRepository,
            WorkService workService,
            TeamService teamService,
            EmployeeService employeeService
    ) {
        this(
                activityRepository,
                new ActivityUpdateRepository(),
                workService,
                teamService,
                employeeService
        );
    }

    public ActivityService(
            ActivityRepository activityRepository,
            ActivityUpdateRepository activityUpdateRepository,
            WorkService workService,
            TeamService teamService,
            EmployeeService employeeService
    ) {
        this.activityRepository = activityRepository;
        this.activityUpdateRepository = activityUpdateRepository;
        this.workService = workService;
        this.teamService = teamService;
        this.employeeService = employeeService;
    }

    // =========================================================
    // CREATE
    // =========================================================

    public Activity createActivity(
            int workId,
            String title,
            String description,
            LocalDate deadline,
            int managerEmployeeId
    ) throws SQLException {

        validateTitle(title);
        validateEmployee(managerEmployeeId);

        Work work = workService.findWorkById(workId);

        if (work.getStatus() == Work.Status.CONCLUIDO) {
            throw new IllegalArgumentException(
                    "Não é possível adicionar atividades a um trabalho concluído."
            );
        }

        validateActivityDeadline(deadline, work);

        if (deadline == null) {
            throw new IllegalArgumentException(
                    "O prazo da atividade é obrigatório."
            );
        }

        if (deadline.isBefore(LocalDate.now())) {
            throw new IllegalArgumentException(
                    "O prazo da atividade não pode ser anterior à data atual."
            );
        }

        validateManagerOwnsWork(
                managerEmployeeId,
                work
        );

        Activity activity = new Activity(
                workId,
                title.trim(),
                normalizeDescription(description),
                deadline
        );

        Activity created = activityRepository.create(activity);

        workService.recalculateWorkStatus(workId);

        return created;
    }

    // =========================================================
    // READ
    // =========================================================

    public Activity findActivityById(
            int activityId
    ) throws SQLException {

        validateActivityId(activityId);

        return activityRepository.findById(activityId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Atividade não encontrada."
                        )
                );
    }

    public List<Activity> findAllActivities()
            throws SQLException {

        return activityRepository.findAll();
    }

    public List<Activity> findActivitiesByWork(
            int workId
    ) throws SQLException {

        workService.findWorkById(workId);

        return activityRepository.findByWork(workId);
    }

    public List<Activity> findActivitiesByEmployee(
            int employeeId
    ) throws SQLException {

        validateEmployee(employeeId);

        return activityRepository.findByEmployee(employeeId);
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public Activity updateActivity(
            Activity activity,
            int managerEmployeeId
    ) throws SQLException {

        if (activity == null) {
            throw new IllegalArgumentException(
                    "A atividade não pode ser nula."
            );
        }

        validateActivityId(activity.getId());
        validateTitle(activity.getTitle());
        validateEmployee(managerEmployeeId);

        Activity existingActivity =
                findActivityById(activity.getId());

        if (existingActivity.getStatus() == Activity.Status.CONCLUIDA) {
            throw new IllegalArgumentException(
                    "Atividades concluídas não podem ser editadas."
            );
        }

        Work work = workService.findWorkById(
                existingActivity.getWorkId()
        );

        if (work.getStatus() == Work.Status.CONCLUIDO) {
            throw new IllegalArgumentException(
                    "Não é possível editar atividades de um trabalho concluído."
            );
        }

        validateActivityDeadline(activity.getDeadline(), work);

        validateManagerOwnsWork(
                managerEmployeeId,
                work
        );

        activity.setWorkId(existingActivity.getWorkId());
        activity.setStatus(existingActivity.getStatus());
        activity.setCreatedAt(existingActivity.getCreatedAt());

        boolean updated = activityRepository.update(activity);

        if (!updated) {
            throw new IllegalArgumentException(
                    "Não foi possível atualizar a atividade."
            );
        }

        return findActivityById(activity.getId());
    }

    // =========================================================
    // HISTORY / UPDATES
    // =========================================================

    public List<ActivityUpdate> findUpdatesByEmployee(
            int activityId,
            int employeeId
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(employeeId);
        findActivityById(activityId);

        if (!activityRepository.isAssigned(activityId, employeeId)) {
            throw new IllegalArgumentException(
                    "O funcionário não está atribuído a esta atividade."
            );
        }

        return activityUpdateRepository.findByActivity(activityId);
    }

    public List<ActivityUpdate> findUpdatesByManager(
            int activityId,
            int managerEmployeeId
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(managerEmployeeId);

        Activity activity = findActivityById(activityId);
        Work work = workService.findWorkById(activity.getWorkId());
        validateManagerOwnsWork(managerEmployeeId, work);

        return activityUpdateRepository.findByActivity(activityId);
    }

    public ActivityUpdate publishUpdateByEmployee(
            int activityId,
            int employeeId,
            String title,
            String description
    ) throws SQLException {

        validateUpdateContent(title, description);
        validateActivityId(activityId);
        validateEmployee(employeeId);

        Activity activity = findActivityById(activityId);

        if (!activityRepository.isAssigned(activityId, employeeId)) {
            throw new IllegalArgumentException(
                    "Somente funcionários atribuídos podem atualizar esta atividade."
            );
        }

        validateActivityCanReceiveUpdates(activity);

        return createPublishedUpdate(
                activityId,
                employeeId,
                title,
                description
        );
    }

    public ActivityUpdate publishUpdateByManager(
            int activityId,
            int managerEmployeeId,
            String title,
            String description
    ) throws SQLException {

        validateUpdateContent(title, description);
        validateActivityId(activityId);
        validateEmployee(managerEmployeeId);

        Activity activity = findActivityById(activityId);
        Work work = workService.findWorkById(activity.getWorkId());
        validateManagerOwnsWork(managerEmployeeId, work);
        validateActivityCanReceiveUpdates(activity);

        return createPublishedUpdate(
                activityId,
                managerEmployeeId,
                title,
                description
        );
    }

    private ActivityUpdate createPublishedUpdate(
            int activityId,
            int employeeId,
            String title,
            String description
    ) throws SQLException {

        return activityUpdateRepository.create(
                new ActivityUpdate(
                        0,
                        activityId,
                        employeeId,
                        ActivityUpdate.Type.ATUALIZACAO,
                        title.trim(),
                        description.trim(),
                        null,
                        null,
                        null
                )
        );
    }

    private void recordStatusChange(
            int activityId,
            int employeeId,
            Activity.Status previousStatus,
            Activity.Status newStatus
    ) throws SQLException {

        if (previousStatus == newStatus) {
            return;
        }

        String previousLabel = formatStatus(previousStatus);
        String newLabel = formatStatus(newStatus);

        activityUpdateRepository.create(
                new ActivityUpdate(
                        0,
                        activityId,
                        employeeId,
                        ActivityUpdate.Type.STATUS,
                        "Status alterado: " + previousLabel + " → " + newLabel,
                        "A atividade passou de " + previousLabel
                                + " para " + newLabel + ".",
                        previousStatus,
                        newStatus,
                        null
                )
        );
    }

    private void validateActivityCanReceiveUpdates(Activity activity) {
        if (activity.getStatus() == Activity.Status.CANCELADA) {
            throw new IllegalArgumentException(
                    "Não é possível publicar atualizações em uma atividade cancelada."
            );
        }

        if (activity.getStatus() == Activity.Status.CONCLUIDA) {
            throw new IllegalArgumentException(
                    "Atividades concluídas permitem apenas consultar o histórico."
            );
        }
    }

    private void validateUpdateContent(
            String title,
            String description
    ) {
        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "O título da atualização é obrigatório."
            );
        }

        if (title.trim().length() > 120) {
            throw new IllegalArgumentException(
                    "O título da atualização deve ter no máximo 120 caracteres."
            );
        }

        if (description == null || description.isBlank()) {
            throw new IllegalArgumentException(
                    "A descrição da atualização é obrigatória."
            );
        }

        if (description.trim().length() > 4000) {
            throw new IllegalArgumentException(
                    "A descrição da atualização deve ter no máximo 4.000 caracteres."
            );
        }
    }

    private String formatStatus(Activity.Status status) {
        return switch (status) {
            case PENDENTE -> "Pendente";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDA -> "Concluída";
            case CANCELADA -> "Cancelada";
        };
    }

    // =========================================================
    // STATUS - EMPLOYEE
    // =========================================================

    public Activity updateStatusByEmployee(
            int activityId,
            int employeeId,
            Activity.Status newStatus
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(employeeId);
        validateStatus(newStatus);

        Activity activity = findActivityById(activityId);

        if (!activityRepository.isAssigned(
                activityId,
                employeeId
        )) {
            throw new IllegalArgumentException(
                    "O funcionário não está atribuído a esta atividade."
            );
        }

        if (activity.getStatus() == Activity.Status.CANCELADA) {
            throw new IllegalArgumentException(
                    "Não é possível alterar uma atividade cancelada."
            );
        }

        if (newStatus == Activity.Status.CANCELADA) {
            throw new IllegalArgumentException(
                    "Funcionários não podem cancelar atividades."
            );
        }

        if (activity.getStatus() == Activity.Status.CONCLUIDA
                && newStatus != Activity.Status.CONCLUIDA) {

            throw new IllegalArgumentException(
                    "Uma atividade concluída não pode voltar "
                            + "para um estado anterior."
            );
        }

        boolean updated = activityRepository.updateStatus(
                activityId,
                newStatus
        );

        if (!updated) {
            throw new IllegalArgumentException(
                    "Não foi possível atualizar o status."
            );
        }

        Activity updatedActivity = findActivityById(activityId);

        recordStatusChange(
                activityId,
                employeeId,
                activity.getStatus(),
                newStatus
        );

        workService.recalculateWorkStatus(
                activity.getWorkId()
        );

        return updatedActivity;
    }

    // =========================================================
    // STATUS - MANAGER
    // =========================================================

    public Activity updateStatusByManager(
            int activityId,
            int managerEmployeeId,
            Activity.Status newStatus
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(managerEmployeeId);
        validateStatus(newStatus);

        Activity activity = findActivityById(activityId);

        Work work = workService.findWorkById(
                activity.getWorkId()
        );

        validateManagerOwnsWork(
                managerEmployeeId,
                work
        );

        if (activity.getStatus() == Activity.Status.CONCLUIDA
                && newStatus != Activity.Status.CONCLUIDA) {

            throw new IllegalArgumentException(
                    "Uma atividade concluída não pode ser reaberta "
                            + "por esta operação."
            );
        }

        boolean updated = activityRepository.updateStatus(
                activityId,
                newStatus
        );

        if (!updated) {
            throw new IllegalArgumentException(
                    "Não foi possível atualizar o status."
            );
        }

        Activity updatedActivity = findActivityById(activityId);

        recordStatusChange(
                activityId,
                managerEmployeeId,
                activity.getStatus(),
                newStatus
        );

        workService.recalculateWorkStatus(
                activity.getWorkId()
        );

        return updatedActivity;
    }

    // =========================================================
    // ASSIGNMENTS
    // =========================================================

    public void assignEmployee(
            int activityId,
            int employeeId,
            int managerEmployeeId
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(employeeId);
        validateEmployee(managerEmployeeId);

        Activity activity = findActivityById(activityId);

        Work work = workService.findWorkById(
                activity.getWorkId()
        );

        validateManagerOwnsWork(
                managerEmployeeId,
                work
        );

        if (activity.getStatus() == Activity.Status.CANCELADA) {
            throw new IllegalArgumentException(
                    "Não é possível atribuir funcionários "
                            + "a uma atividade cancelada."
            );
        }

        if (activity.getStatus() == Activity.Status.CONCLUIDA) {
            throw new IllegalArgumentException(
                    "Não é possível alterar atribuições de uma atividade concluída."
            );
        }

        if (activityRepository.isAssigned(
                activityId,
                employeeId
        )) {
            throw new IllegalArgumentException(
                    "O funcionário já está atribuído a esta atividade."
            );
        }

        if (!teamService.isEmployeeInTeam(
                work.getTeamId(),
                employeeId
        )) {
            throw new IllegalArgumentException(
                    "O funcionário não pertence à equipe "
                            + "responsável pelo trabalho."
            );
        }

        ActivityAssignment assignment =
                new ActivityAssignment(
                        activityId,
                        employeeId
                );

        activityRepository.assignEmployee(assignment);
    }

    public void removeAssignment(
            int activityId,
            int employeeId,
            int managerEmployeeId
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(employeeId);
        validateEmployee(managerEmployeeId);

        Activity activity = findActivityById(activityId);

        Work work = workService.findWorkById(
                activity.getWorkId()
        );

        validateManagerOwnsWork(
                managerEmployeeId,
                work
        );

        if (work.getStatus() == Work.Status.CONCLUIDO) {
            throw new IllegalArgumentException(
                    "Não é possível alterar atribuições de um trabalho concluído."
            );
        }

        if (activity.getStatus() == Activity.Status.CONCLUIDA) {
            throw new IllegalArgumentException(
                    "Não é possível alterar atribuições de uma atividade concluída."
            );
        }

        if (!activityRepository.isAssigned(
                activityId,
                employeeId
        )) {
            throw new IllegalArgumentException(
                    "O funcionário não está atribuído a esta atividade."
            );
        }

        boolean removed = activityRepository.removeAssignment(
                activityId,
                employeeId
        );

        if (!removed) {
            throw new IllegalArgumentException(
                    "Não foi possível remover a atribuição."
            );
        }
    }

    public List<ActivityAssignment> findAssignments(
            int activityId,
            int managerEmployeeId
    ) throws SQLException {

        validateActivityId(activityId);
        validateEmployee(managerEmployeeId);

        Activity activity = findActivityById(activityId);

        Work work = workService.findWorkById(
                activity.getWorkId()
        );

        validateManagerOwnsWork(
                managerEmployeeId,
                work
        );

        return activityRepository.findAssignments(activityId);
    }

    // =========================================================
    // VALIDATIONS
    // =========================================================

    private void validateManagerOwnsWork(
            int managerEmployeeId,
            Work work
    ) throws SQLException {

        Team team = teamService.findTeamById(
                work.getTeamId()
        );

        if (team.getManagerEmployeeId() != managerEmployeeId) {
            throw new IllegalArgumentException(
                    "O gestor não possui permissão para gerenciar "
                            + "este trabalho."
            );
        }
    }

    /**
     * Garante que o prazo de uma atividade não ultrapasse o prazo final
     * definido para o trabalho ao qual ela pertence.
     */
    private void validateActivityDeadline(
            LocalDate activityDeadline,
            Work work
    ) {

        if (activityDeadline != null
                && work.getDeadline() != null
                && activityDeadline.isAfter(work.getDeadline())) {

            throw new IllegalArgumentException(
                    "O prazo da atividade não pode ser posterior "
                            + "ao prazo final do trabalho ("
                            + work.getDeadline() + ")."
            );
        }
    }

    private void validateEmployee(int employeeId) {

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "ID de funcionário inválido."
            );
        }

        employeeService.findEmployeeById(employeeId);
    }

    private void validateActivityId(int activityId) {

        if (activityId <= 0) {
            throw new IllegalArgumentException(
                    "ID de atividade inválido."
            );
        }
    }

    private void validateTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "O título da atividade é obrigatório."
            );
        }

        if (title.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "O título deve ter no máximo 150 caracteres."
            );
        }
    }

    private void validateStatus(Activity.Status status) {

        if (status == null) {
            throw new IllegalArgumentException(
                    "Status inválido."
            );
        }
    }

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
}
