
package br.com.plataforma.errorreport.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.errorreport.model.ErrorReport;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class ErrorReportRepository {

    public ErrorReport save(ErrorReport report) {

        String employeeSql = """
                SELECT id
                FROM employees
                WHERE lower(email) = lower(?)
                """;

        String reportSql = """
                INSERT INTO error_reports (
                    employee_id,
                    reporter_name,
                    description,
                    created_at
                )
                VALUES (?, ?, ?, ?)
                """;

        try {
            int employeeId;

            // Consulta o banco administrativo.
            try (Connection connection =
                         Database.getAdministrativeConnection();
                 PreparedStatement statement =
                         connection.prepareStatement(employeeSql)) {

                statement.setString(1, report.getReporterEmail());

                try (ResultSet resultSet = statement.executeQuery()) {

                    if (!resultSet.next()) {
                        throw new IllegalArgumentException(
                                "Funcionário não encontrado para o e-mail informado."
                        );
                    }

                    employeeId = resultSet.getInt("id");
                }
            }

            int generatedId;

            // Grava o relato no banco da aplicação.
            try (Connection connection = Database.getConnection();
                 PreparedStatement statement =
                         connection.prepareStatement(reportSql)) {

                statement.setInt(1, employeeId);
                statement.setString(2, report.getReporterName());
                statement.setString(3, report.getDescription());
                statement.setString(
                        4,
                        report.getCreatedAt().toString()
                );

                statement.executeUpdate();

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
