package br.com.plataforma.team.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class TeamRepository {

    // =========================================================
    // CREATE
    // =========================================================

    public Team create(Team team) throws SQLException {

        String sql = """
                INSERT INTO teams (
                    name,
                    description,
                    manager_employee_id
                )
                VALUES (?, ?, ?);
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, team.getName());
            statement.setString(2, team.getDescription());
            statement.setInt(3, team.getManagerEmployeeId());

            statement.executeUpdate();

            try (Statement idStatement = connection.createStatement();
                 ResultSet resultSet = idStatement.executeQuery(
                         "SELECT last_insert_rowid();"
                 )) {

                if (resultSet.next()) {
                    team.setId(resultSet.getInt(1));
                }
            }

            team.setCreatedAt(LocalDateTime.now());

            return team;
        }
    }

    // =========================================================
    // READ
    // =========================================================

    public Optional<Team> findById(int id) throws SQLException {

        String sql = """
                SELECT *
                FROM teams
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {

                if (resultSet.next()) {
                    return Optional.of(mapResultSet(resultSet));
                }
            }
        }

        return Optional.empty();
    }

    public List<Team> findAll() throws SQLException {

        String sql = """
                SELECT *
                FROM teams
                ORDER BY name;
                """;

        List<Team> teams = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                teams.add(mapResultSet(resultSet));
            }
        }

        return teams;
    }

    public List<Team> findByManager(int managerEmployeeId)
            throws SQLException {

        String sql = """
                SELECT *
                FROM teams
                WHERE manager_employee_id = ?
                ORDER BY name;
                """;

        List<Team> teams = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, managerEmployeeId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    teams.add(mapResultSet(resultSet));
                }
            }
        }

        return teams;
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public boolean update(Team team) throws SQLException {

        String sql = """
                UPDATE teams
                SET name = ?,
                    description = ?,
                    manager_employee_id = ?
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, team.getName());
            statement.setString(2, team.getDescription());
            statement.setInt(3, team.getManagerEmployeeId());
            statement.setInt(4, team.getId());

            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // DELETE
    // =========================================================

    public boolean delete(int teamId) throws SQLException {

        String sql = """
                DELETE FROM teams
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);

            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // TEAM MEMBERS
    // =========================================================

    public void addMember(TeamMember member) throws SQLException {

        String sql = """
                INSERT INTO team_members (
                    team_id,
                    employee_id
                )
                VALUES (?, ?);
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, member.getTeamId());
            statement.setInt(2, member.getEmployeeId());

            statement.executeUpdate();
        }
    }

    public boolean removeMember(
            int teamId,
            int employeeId
    ) throws SQLException {

        String sql = """
                DELETE FROM team_members
                WHERE team_id = ?
                  AND employee_id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);
            statement.setInt(2, employeeId);

            return statement.executeUpdate() > 0;
        }
    }

    public List<TeamMember> findMembers(int teamId)
            throws SQLException {

        String sql = """
                SELECT *
                FROM team_members
                WHERE team_id = ?
                ORDER BY employee_id;
                """;

        List<TeamMember> members = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    members.add(new TeamMember(
                            resultSet.getInt("team_id"),
                            resultSet.getInt("employee_id"),
                            parseDateTime(
                                    resultSet.getString("joined_at")
                            )
                    ));
                }
            }
        }

        return members;
    }

    public boolean isMember(
            int teamId,
            int employeeId
    ) throws SQLException {

        String sql = """
                SELECT 1
                FROM team_members
                WHERE team_id = ?
                  AND employee_id = ?
                LIMIT 1;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);
            statement.setInt(2, employeeId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // =========================================================
    // MAPPING
    // =========================================================

    private Team mapResultSet(ResultSet resultSet)
            throws SQLException {

        return new Team(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getString("description"),
                resultSet.getInt("manager_employee_id"),
                parseDateTime(resultSet.getString("created_at"))
        );
    }

    private LocalDateTime parseDateTime(String value) {

        if (value == null) {
            return null;
        }

        return LocalDateTime.parse(
                value.replace(" ", "T")
        );
    }
    
    public List<Team> findByEmployee(int employeeId)
            throws SQLException {

        String sql = """
                SELECT DISTINCT t.*
                FROM teams t
                INNER JOIN team_members tm
                    ON tm.team_id = t.id
                WHERE tm.employee_id = ?
                ORDER BY t.name;
                """;

        List<Team> teams = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    teams.add(mapResultSet(resultSet));
                }
            }
        }

        return teams;
    }
    
}
