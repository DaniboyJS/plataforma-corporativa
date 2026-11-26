
package br.com.plataforma.work.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.work.model.Work;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class WorkRepository {

    // =========================================================
    // CREATE
    // =========================================================

    public Work create(Work work) throws SQLException {

        String sql = """
                INSERT INTO works (
                    title,
                    description,
                    team_id,
                    created_by_employee_id,
                    status,
                    start_date,
                    deadline
                )
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, work.getTitle());
            statement.setString(2, work.getDescription());
            statement.setInt(3, work.getTeamId());
            statement.setInt(4, work.getCreatedByEmployeeId());
            statement.setString(5, work.getStatus().name());
            statement.setString(
                    6,
                    work.getStartDate() != null
                            ? work.getStartDate().toString()
                            : null
            );
            statement.setString(
                    7,
                    work.getDeadline() != null
                            ? work.getDeadline().toString()
                            : null
            );

            statement.executeUpdate();

            try (Statement idStatement = connection.createStatement();
                 ResultSet resultSet = idStatement.executeQuery(
                         "SELECT last_insert_rowid();"
                 )) {

                if (resultSet.next()) {
                    work.setId(resultSet.getInt(1));
                }
            }

            return findById(work.getId())
                    .orElseThrow(() ->
                            new SQLException(
                                    "Trabalho criado, mas não foi possível recuperá-lo."
                            )
                    );
        }
    }

    // =========================================================
    // READ
    // =========================================================

    public Optional<Work> findById(int id) throws SQLException {

        String sql = """
                SELECT *
                FROM works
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

    public List<Work> findAll() throws SQLException {

        String sql = """
                SELECT *
                FROM works
                ORDER BY created_at DESC;
                """;

        List<Work> works = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                works.add(mapResultSet(resultSet));
            }
        }

        return works;
    }

    public List<Work> findByTeam(int teamId) throws SQLException {

        String sql = """
                SELECT *
                FROM works
                WHERE team_id = ?
                ORDER BY created_at DESC;
                """;

        List<Work> works = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, teamId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    works.add(mapResultSet(resultSet));
                }
            }
        }

        return works;
    }

    public List<Work> findByCreator(
            int createdByEmployeeId
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM works
                WHERE created_by_employee_id = ?
                ORDER BY created_at DESC;
                """;

        List<Work> works = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, createdByEmployeeId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    works.add(mapResultSet(resultSet));
                }
            }
        }

        return works;
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public boolean update(Work work) throws SQLException {

        String sql = """
                UPDATE works
                SET title = ?,
                    description = ?,
                    team_id = ?,
                    start_date = ?,
                    deadline = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, work.getTitle());
            statement.setString(2, work.getDescription());
            statement.setInt(3, work.getTeamId());

            statement.setString(
                    4,
                    work.getStartDate() != null
                            ? work.getStartDate().toString()
                            : null
            );

            statement.setString(
                    5,
                    work.getDeadline() != null
                            ? work.getDeadline().toString()
                            : null
            );

            statement.setInt(6, work.getId());

            return statement.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(
            int workId,
            Work.Status status
    ) throws SQLException {

        String sql = """
                UPDATE works
                SET status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status.name());
            statement.setInt(2, workId);

            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // DELETE
    // =========================================================

    public boolean delete(int workId) throws SQLException {

        String sql = """
                DELETE FROM works
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, workId);

            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // MAPPING
    // =========================================================

    private Work mapResultSet(ResultSet resultSet)
            throws SQLException {

        return new Work(
                resultSet.getInt("id"),
                resultSet.getString("title"),
                resultSet.getString("description"),
                resultSet.getInt("team_id"),
                resultSet.getInt("created_by_employee_id"),
                Work.Status.valueOf(resultSet.getString("status")),
                parseDate(resultSet.getString("start_date")),
                parseDate(resultSet.getString("deadline")),
                parseDateTime(resultSet.getString("created_at")),
                parseDateTime(resultSet.getString("updated_at"))
        );
    }

    private LocalDate parseDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return LocalDate.parse(value);
    }

    private LocalDateTime parseDateTime(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        return LocalDateTime.parse(
                value.replace(" ", "T")
        );
    }
}
