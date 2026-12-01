package br.com.plataforma.team.service;

import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;
import br.com.plataforma.team.repository.TeamRepository;

import java.sql.SQLException;
import java.util.List;

public class TeamService {

    private final TeamRepository teamRepository;
    private final EmployeeService employeeService;

    public TeamService(
            TeamRepository teamRepository,
            EmployeeService employeeService
    ) {
        this.teamRepository = teamRepository;
        this.employeeService = employeeService;
    }

    // =========================================================
    // CREATE
    // =========================================================

    public Team createTeam(
            String name,
            String description,
            int managerEmployeeId
    ) throws SQLException {

        validateTeamName(name);

        validateEmployeeExists(managerEmployeeId);

        Team team = new Team(
                name.trim(),
                normalizeDescription(description),
                managerEmployeeId
        );

        return teamRepository.create(team);
    }

    // =========================================================
    // READ
    // =========================================================

    public Team findTeamById(int teamId) throws SQLException {

        validateTeamId(teamId);

        return teamRepository.findById(teamId)
                .orElseThrow(() ->
                        new IllegalArgumentException(
                                "Equipe não encontrada."
                        )
                );
    }

    public List<Team> findAllTeams() throws SQLException {

        return teamRepository.findAll();
    }

    public List<Team> findTeamsByManager(
            int managerEmployeeId
    ) throws SQLException {

        validateEmployeeExists(managerEmployeeId);

        return teamRepository.findByManager(managerEmployeeId);
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public Team updateTeam(Team team) throws SQLException {

        if (team == null) {
            throw new IllegalArgumentException(
                    "A equipe não pode ser nula."
            );
        }

        validateTeamId(team.getId());
        validateTeamName(team.getName());
        validateEmployeeExists(team.getManagerEmployeeId());

        Team existingTeam = findTeamById(team.getId());

        team.setCreatedAt(existingTeam.getCreatedAt());

        boolean updated = teamRepository.update(team);

        if (!updated) {
            throw new IllegalArgumentException(
                    "Não foi possível atualizar a equipe."
            );
        }

        return team;
    }

    // =========================================================
    // DELETE
    // =========================================================

    public void deleteTeam(int teamId) throws SQLException {

        validateTeamId(teamId);

        findTeamById(teamId);

        boolean deleted = teamRepository.delete(teamId);

        if (!deleted) {
            throw new IllegalArgumentException(
                    "Não foi possível excluir a equipe."
            );
        }
    }

    // =========================================================
    // MEMBERS
    // =========================================================

    public void addEmployeeToTeam(
            int teamId,
            int employeeId
    ) throws SQLException {

        validateTeamId(teamId);
        validateEmployeeExists(employeeId);

        findTeamById(teamId);

        if (teamRepository.isMember(teamId, employeeId)) {
            throw new IllegalArgumentException(
                    "O funcionário já pertence a esta equipe."
            );
        }

        TeamMember member = new TeamMember(
                teamId,
                employeeId
        );

        teamRepository.addMember(member);
    }

    public void removeEmployeeFromTeam(
            int teamId,
            int employeeId
    ) throws SQLException {

        validateTeamId(teamId);
        validateEmployeeExists(employeeId);

        findTeamById(teamId);

        if (!teamRepository.isMember(teamId, employeeId)) {
            throw new IllegalArgumentException(
                    "O funcionário não pertence a esta equipe."
            );
        }

        boolean removed = teamRepository.removeMember(
                teamId,
                employeeId
        );

        if (!removed) {
            throw new IllegalArgumentException(
                    "Não foi possível remover o funcionário da equipe."
            );
        }
    }

    public List<TeamMember> findTeamMembers(
            int teamId
    ) throws SQLException {

        validateTeamId(teamId);

        findTeamById(teamId);

        return teamRepository.findMembers(teamId);
    }

    public boolean isEmployeeInTeam(
            int teamId,
            int employeeId
    ) throws SQLException {

        validateTeamId(teamId);
        validateEmployeeExists(employeeId);

        findTeamById(teamId);

        return teamRepository.isMember(teamId, employeeId);
    }

    // =========================================================
    // VALIDATIONS
    // =========================================================

    private void validateTeamName(String name) {

        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException(
                    "O nome da equipe é obrigatório."
            );
        }

        if (name.trim().length() > 100) {
            throw new IllegalArgumentException(
                    "O nome da equipe deve ter no máximo 100 caracteres."
            );
        }
    }

    private void validateTeamId(int teamId) {

        if (teamId <= 0) {
            throw new IllegalArgumentException(
                    "ID de equipe inválido."
            );
        }
    }

    private void validateEmployeeExists(int employeeId) {

        if (employeeId <= 0) {
            throw new IllegalArgumentException(
                    "ID de funcionário inválido."
            );
        }

        employeeService.findEmployeeById(employeeId);
    }

    private String normalizeDescription(String description) {

        if (description == null || description.isBlank()) {
            return null;
        }

        return description.trim();
    }
    
    public List<Team> findTeamsByEmployee(
            int employeeId
    ) throws SQLException {

        validateEmployeeExists(employeeId);

        return teamRepository.findByEmployee(employeeId);
    }
}
