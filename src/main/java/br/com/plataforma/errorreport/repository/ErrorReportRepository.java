package br.com.plataforma.errorreport.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.errorreport.model.ErrorReport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ErrorReportRepository {

    public ErrorReport save(ErrorReport report) {

        String sql = """
                INSERT INTO error_reports (
                    employee_id,
                    reporter_name,
                    description,
                    created_at
                )
                SELECT
                    id,
                    ?,
                    ?,
                    ?
                FROM employees
                WHERE email = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, report.getReporterName());
            statement.setString(2, report.getDescription());
            statement.setString(3, report.getCreatedAt().toString());
            statement.setString(4, report.getReporterEmail());

            int affectedRows = statement.executeUpdate();

            if (affectedRows == 0) {
                throw new IllegalArgumentException(
                        "Funcionário não encontrado para o e-mail informado."
                );
            }

            int generatedId;

            try (PreparedStatement idStatement =
                         connection.prepareStatement(
                                 "SELECT last_insert_rowid()"
                         );
                 ResultSet resultSet = idStatement.executeQuery()) {

                if (!resultSet.next()) {
                    throw new SQLException(
                            "Não foi possível recuperar o ID do relato."
                    );
                }

                generatedId = resultSet.getInt(1);
            }

            return new ErrorReport(
                    generatedId,
                    report.getReporterName(),
                    report.getReporterEmail(),
                    report.getDescription(),
                    report.getCreatedAt()
            );

        } catch (SQLException e) {

            throw new RuntimeException(
                    "Erro ao salvar o relato no banco de dados.",
                    e
            );
        }
    }
}
