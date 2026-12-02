package br.com.plataforma.activity.repository;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.model.ActivityUpdate;
import br.com.plataforma.database.Database;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class ActivityUpdateRepository {

    public ActivityUpdate create(ActivityUpdate update)
            throws SQLException {

        String sql = """
                INSERT INTO activity_updates (
                    activity_id,
                    employee_id,
                    type,
                    title,
                    description,
                    previous_status,
                    new_status
                )
                VALUES (?, ?, ?, ?, ?, ?, ?);
                """;

        int generatedId;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, update.getActivityId());
            statement.setInt(2, update.getEmployeeId());
            statement.setString(3, update.getType().name());
            statement.setString(4, update.getTitle());
            statement.setString(5, update.getDescription());
            statement.setString(
                    6,
                    update.getPreviousStatus() == null
                            ? null
                            : update.getPreviousStatus().name()
            );
            statement.setString(
                    7,
                    update.getNewStatus() == null
                            ? null
                            : update.getNewStatus().name()
            );

            statement.executeUpdate();

            try (Statement idStatement = connection.createStatement();
                 ResultSet resultSet = idStatement.executeQuery(
                         "SELECT last_insert_rowid();"
                 )) {

                if (!resultSet.next()) {
                    throw new SQLException(
                            "Não foi possível recuperar o ID da atualização."
                    );
                }

                generatedId = resultSet.getInt(1);
            }
        }

        return findById(generatedId)
                .orElseThrow(() -> new SQLException(
                        "Atualização criada, mas não foi possível recuperá-la."
                ));
    }

    public List<ActivityUpdate> findByActivity(int activityId)
            throws SQLException {

        String sql = """
                SELECT *
                FROM activity_updates
                WHERE activity_id = ?
                ORDER BY created_at DESC, id DESC;
                """;

        List<ActivityUpdate> updates = new ArrayList<>();

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setInt(1, activityId);

            try (ResultSet resultSet = statement.executeQuery()) {
                while (resultSet.next()) {
                    updates.add(mapResultSet(resultSet));
                }
            }
        }

        return updates;
    }

    private Optional<ActivityUpdate> findById(int id)
            throws SQLException {

        String sql = """
                SELECT *
                FROM activity_updates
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

    private ActivityUpdate mapResultSet(ResultSet resultSet)
            throws SQLException {

        String previousStatus = resultSet.getString("previous_status");
        String newStatus = resultSet.getString("new_status");
        String createdAt = resultSet.getString("created_at");

        return new ActivityUpdate(
                resultSet.getInt("id"),
                resultSet.getInt("activity_id"),
                resultSet.getInt("employee_id"),
                ActivityUpdate.Type.valueOf(resultSet.getString("type")),
                resultSet.getString("title"),
                resultSet.getString("description"),
                previousStatus == null
                        ? null
                        : Activity.Status.valueOf(previousStatus),
                newStatus == null
                        ? null
                        : Activity.Status.valueOf(newStatus),
                parseDateTime(createdAt)
        );
    }

    private LocalDateTime parseDateTime(String value) {
        if (value == null) {
            return null;
        }

        return LocalDateTime.parse(value.replace(" ", "T"));
    }
}
