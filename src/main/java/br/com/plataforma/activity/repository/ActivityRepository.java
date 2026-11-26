package br.com.plataforma.activity.repository;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.model.ActivityAssignment;
import br.com.plataforma.database.Database;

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

public class ActivityRepository {

    // =========================================================
    // CREATE
    // =========================================================

    public Activity create(Activity activity) throws SQLException {

        String sql = """
                INSERT INTO activities (
                    work_id,
                    title,
                    description,
                    status,
                    deadline
                )
                VALUES (?, ?, ?, ?, ?);
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, activity.getWorkId());
            statement.setString(2, activity.getTitle());
            statement.setString(3, activity.getDescription());
            statement.setString(4, activity.getStatus().name());

            statement.setString(
                    5,
                    activity.getDeadline() != null
                            ? activity.getDeadline().toString()
                            : null
            );

            statement.executeUpdate();

            try (Statement idStatement = connection.createStatement();
                 ResultSet resultSet = idStatement.executeQuery(
                         "SELECT last_insert_rowid();"
                 )) {

                if (resultSet.next()) {
                    activity.setId(resultSet.getInt(1));
                }
            }

            return findById(activity.getId())
                    .orElseThrow(() ->
                            new SQLException(
                                    "Atividade criada, mas não foi possível recuperá-la."
                            )
                    );
        }
    }

    // =========================================================
    // READ
    // =========================================================

    public Optional<Activity> findById(int id)
            throws SQLException {

        String sql = """
                SELECT *
                FROM activities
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

    public List<Activity> findAll() throws SQLException {

        String sql = """
                SELECT *
                FROM activities
                ORDER BY created_at DESC;
                """;

        List<Activity> activities = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                activities.add(mapResultSet(resultSet));
            }
        }

        return activities;
    }

    public List<Activity> findByWork(int workId)
            throws SQLException {

        String sql = """
                SELECT *
                FROM activities
                WHERE work_id = ?
                ORDER BY created_at;
                """;

        List<Activity> activities = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, workId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    activities.add(mapResultSet(resultSet));
                }
            }
        }

        return activities;
    }

    public List<Activity> findByEmployee(int employeeId)
            throws SQLException {

        String sql = """
                SELECT a.*
                FROM activities a
                INNER JOIN activity_assignments aa
                    ON a.id = aa.activity_id
                WHERE aa.employee_id = ?
                ORDER BY a.deadline, a.created_at;
                """;

        List<Activity> activities = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {
                    activities.add(mapResultSet(resultSet));
                }
            }
        }

        return activities;
    }

    // =========================================================
    // UPDATE
    // =========================================================

    public boolean update(Activity activity)
            throws SQLException {

        String sql = """
                UPDATE activities
                SET title = ?,
                    description = ?,
                    deadline = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, activity.getTitle());
            statement.setString(2, activity.getDescription());

            statement.setString(
                    3,
                    activity.getDeadline() != null
                            ? activity.getDeadline().toString()
                            : null
            );

            statement.setInt(4, activity.getId());

            return statement.executeUpdate() > 0;
        }
    }

    public boolean updateStatus(
            int activityId,
            Activity.Status status
    ) throws SQLException {

        String sql = """
                UPDATE activities
                SET status = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, status.name());
            statement.setInt(2, activityId);

            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // DELETE
    // =========================================================

    public boolean delete(int activityId)
            throws SQLException {

        String sql = """
                DELETE FROM activities
                WHERE id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, activityId);

            return statement.executeUpdate() > 0;
        }
    }

    // =========================================================
    // ASSIGNMENTS
    // =========================================================

    public void assignEmployee(
            ActivityAssignment assignment
    ) throws SQLException {

        String sql = """
                INSERT INTO activity_assignments (
                    activity_id,
                    employee_id
                )
                VALUES (?, ?);
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, assignment.getActivityId());
            statement.setInt(2, assignment.getEmployeeId());

            statement.executeUpdate();
        }
    }

    public boolean removeAssignment(
            int activityId,
            int employeeId
    ) throws SQLException {

        String sql = """
                DELETE FROM activity_assignments
                WHERE activity_id = ?
                  AND employee_id = ?;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, activityId);
            statement.setInt(2, employeeId);

            return statement.executeUpdate() > 0;
        }
    }

    public List<ActivityAssignment> findAssignments(
            int activityId
    ) throws SQLException {

        String sql = """
                SELECT *
                FROM activity_assignments
                WHERE activity_id = ?
                ORDER BY employee_id;
                """;

        List<ActivityAssignment> assignments = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, activityId);

            try (ResultSet resultSet = statement.executeQuery()) {

                while (resultSet.next()) {

                    assignments.add(new ActivityAssignment(
                            resultSet.getInt("activity_id"),
                            resultSet.getInt("employee_id"),
                            parseDateTime(
                                    resultSet.getString("assigned_at")
                            )
                    ));
                }
            }
        }

        return assignments;
    }

    public boolean isAssigned(
            int activityId,
            int employeeId
    ) throws SQLException {

        String sql = """
                SELECT 1
                FROM activity_assignments
                WHERE activity_id = ?
                  AND employee_id = ?
                LIMIT 1;
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, activityId);
            statement.setInt(2, employeeId);

            try (ResultSet resultSet = statement.executeQuery()) {
                return resultSet.next();
            }
        }
    }

    // =========================================================
    // MAPPING
    // =========================================================

    private Activity mapResultSet(ResultSet resultSet)
            throws SQLException {

        return new Activity(
                resultSet.getInt("id"),
                resultSet.getInt("work_id"),
                resultSet.getString("title"),
                resultSet.getString("description"),
                Activity.Status.valueOf(
                        resultSet.getString("status")
                ),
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
