package br.com.plataforma.work.service;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.repository.ActivityRepository;
import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.service.TeamService;
import br.com.plataforma.work.model.Work;
import br.com.plataforma.work.repository.WorkRepository;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class WorkService {

    private final WorkRepository workRepository;
    private final ActivityRepository activityRepository;
    private final TeamService teamService;
    private final EmployeeService employeeService;

    public WorkService(
            WorkRepository workRepository,
            ActivityRepository activityRepository,
            TeamService teamService,
            EmployeeService employeeService
    ) {
        this.workRepository = workRepository;
        this.activityRepository = activityRepository;
        this.teamService = teamService;
        this.employeeService = employeeService;
    }

    // =========================================================
    // CREATE
    // =========================================================

    public Work createWork(
            String title,
            String description,
            int teamId,
            int managerEmployeeId,
            LocalDate startDate,
            LocalDate deadline
    ) throws SQLException {

        validateTitle(title);
        validateDates(startDate, deadline);
        validateEmployee(managerEmployeeId);

        validateManagerOwnsTeam(
                managerEmployeeId,
                teamId
        );

        Work work = new Work(
                title.trim(),
                normalizeDescription(description),
                teamId,
                managerEmployeeId,
                startDate,
                deadline
        );

        return workRepository.create(work);
    }

    // =========================================================
    // READ
    // =========================================================

    public Work findWorkById(int workId) throws SQLException {

        validateWorkId(workId);

        return workRepository.findById(workId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Trabalho não encontrado."
                        )
                );
    }

    public List<Work> findAllWorks() throws SQLException {

        return workRepository.findAll();
    }

    public List<Work> findWorksByTeam(int teamId)
            throws SQLException {

        teamService.findTeamById(teamId);

        return workRepository.findByTeam(teamId);
    }

    public List<Work> findWorksByManager(
            int managerEmployeeId
    ) throws SQLException {

        validateEmployee(managerEmployeeId);

        List<Team> managedTeams =
                teamService.findTeamsByManager(managerEmployeeId);

        List<Work> works = new ArrayList<>();

        for (Team team : managedTeams) {
            works.addAll(
                    workRepository.findByTeam(team.getId())
            );
        }

        return works;
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public Work updateWork(
            Work work,
            int managerEmployeeId
    ) throws SQLException {

        if (work == null) {
            throw new IllegalArgumentException(
                    "O trabalho não pode ser nulo."
            );
        }

        validateWorkId(work.getId());
        validateTitle(work.getTitle());
        validateDates(
                work.getStartDate(),
                work.getDeadline()
        );

        validateEmployee(managerEmployeeId);

        Work existingWork = findWorkById(work.getId());

        if (existingWork.getStatus() == Work.Status.CONCLUIDO) {
            throw new IllegalArgumentException(
                    "Trabalhos concluídos não podem ser editados."
            );
        }

        validateManagerOwnsTeam(
                managerEmployeeId,
                existingWork.getTeamId()
        );

        validateManagerOwnsTeam(
                managerEmployeeId,
                work.getTeamId()
        );

        // Não permite antecipar o prazo final do trabalho para uma data
        // anterior ao prazo de alguma atividade já cadastrada.
        validateWorkDeadlineAgainstActivities(
                work.getDeadline(),
                activityRepository.findByWork(work.getId())
        );

        work.setCreatedByEmployeeId(
                existingWork.getCreatedByEmployeeId()
        );

        // O status é calculado pelas atividades.
        work.setStatus(existingWork.getStatus());

        work.setCreatedAt(existingWork.getCreatedAt());

        boolean updated = workRepository.update(work);

        if (!updated) {
            throw new IllegalArgumentException(
                    "Não foi possível atualizar o trabalho."
            );
        }

        return findWorkById(work.getId());
    }

    // =========================================================
    // DELETE
    // =========================================================

    public void deleteWork(
            int workId,
            int managerEmployeeId
    ) throws SQLException {

        validateWorkId(workId);
        validateEmployee(managerEmployeeId);

        Work work = findWorkById(workId);

        validateManagerOwnsTeam(
                managerEmployeeId,
                work.getTeamId()
        );

        List<Activity> activities =
                activityRepository.findByWork(workId);

        if (!activities.isEmpty()) {
            throw new IllegalArgumentException(
                    "Não é possível excluir um trabalho "
                            + "que possui atividades cadastradas."
            );
        }

        boolean deleted = workRepository.delete(workId);

        if (!deleted) {
            throw new IllegalArgumentException(
                    "Não foi possível excluir o trabalho."
            );
        }
    }

    // =========================================================
    // STATUS CONSOLIDATION
    // =========================================================

    public Work recalculateWorkStatus(
            int workId
    ) throws SQLException {

        validateWorkId(workId);

        Work work = findWorkById(workId);

        List<Activity> activities =
                activityRepository.findByWork(workId);

        Work.Status calculatedStatus =
                calculateStatus(activities);

        if (work.getStatus() != calculatedStatus) {

            workRepository.updateStatus(
                    workId,
                    calculatedStatus
            );
        }

        return findWorkById(workId);
    }

    private Work.Status calculateStatus(
            List<Activity> activities
    ) {

        if (activities.isEmpty()) {
            return Work.Status.PLANEJADO;
        }

        int activeActivities = 0;
        int completedActivities = 0;
        int canceledActivities = 0;

        for (Activity activity : activities) {

            switch (activity.getStatus()) {

                case PENDENTE:
                    break;

                case EM_ANDAMENTO:
                    activeActivities++;
                    break;

                case CONCLUIDA:
                    completedActivities++;
                    break;

                case CANCELADA:
                    canceledActivities++;
                    break;
            }
        }

        int totalRelevantActivities =
                activities.size() - canceledActivities;

        if (totalRelevantActivities == 0) {
            return Work.Status.CANCELADO;
        }

        if (completedActivities == totalRelevantActivities) {
            return Work.Status.CONCLUIDO;
        }

        if (activeActivities > 0 || completedActivities > 0) {
            return Work.Status.EM_ANDAMENTO;
        }

        return Work.Status.PLANEJADO;
    }

    // =========================================================
    // PROGRESS
    // =========================================================

    public double calculateProgress(
            int workId
    ) throws SQLException {

        validateWorkId(workId);

        findWorkById(workId);

        List<Activity> activities =
                activityRepository.findByWork(workId);

        if (activities.isEmpty()) {
            return 0.0;
        }

        int completedActivities = 0;
        int canceledActivities = 0;

        for (Activity activity : activities) {

            if (activity.getStatus() == Activity.Status.CONCLUIDA) {
                completedActivities++;
            }

            if (activity.getStatus() == Activity.Status.CANCELADA) {
                canceledActivities++;
            }
        }

        int totalRelevantActivities =
                activities.size() - canceledActivities;

        if (totalRelevantActivities == 0) {
            return 0.0;
        }

        return (completedActivities * 100.0)
                / totalRelevantActivities;
    }

    // =========================================================
    // VALIDATIONS
    // =========================================================

    private void validateManagerOwnsTeam(
            int managerEmployeeId,
            int teamId
    ) throws SQLException {

        Team team = teamService.findTeamById(teamId);

        if (team.getManagerEmployeeId() != managerEmployeeId) {
            throw new IllegalArgumentException(
                    "O gestor não possui permissão para gerenciar "
                            + "esta equipe."
            );
        }
    }

    private void validateWorkDeadlineAgainstActivities(
            LocalDate workDeadline,
            List<Activity> activities
    ) {

        if (workDeadline == null) {
            return;
        }

        for (Activity activity : activities) {
            LocalDate activityDeadline = activity.getDeadline();

            if (activityDeadline != null
                    && activityDeadline.isAfter(workDeadline)) {
                throw new IllegalArgumentException(
                        "O novo prazo final do trabalho não pode ser anterior "
                                + "ao prazo da atividade \""
                                + activity.getTitle() + "\" ("
                                + activityDeadline + ")."
                );
            }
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

    private void validateWorkId(int workId) {

        if (workId <= 0) {
            throw new IllegalArgumentException(
                    "ID de trabalho inválido."
            );
        }
    }

    private void validateTitle(String title) {

        if (title == null || title.isBlank()) {
            throw new IllegalArgumentException(
                    "O título do trabalho é obrigatório."
            );
        }

        if (title.trim().length() > 150) {
            throw new IllegalArgumentException(
                    "O título deve ter no máximo 150 caracteres."
            );
        }
    }

    private void validateDates(
            LocalDate startDate,
            LocalDate deadline
    ) {

        if (startDate != null && deadline != null
                && deadline.isBefore(startDate)) {

            throw new IllegalArgumentException(
                    "O prazo não pode ser anterior à data de início."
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
