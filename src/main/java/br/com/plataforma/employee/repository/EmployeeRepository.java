package br.com.plataforma.employee.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.Employee;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class EmployeeRepository {

    public Optional<Employee> findById(int id) {
        String sql = """
                SELECT id, name, email
                FROM employees
                WHERE id = ?
                """;

        try (Connection connection =
                     Database.getAdministrativeConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, id);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapEmployee(resultSet));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao buscar funcionário pelo ID.", e
            );
        }

        return Optional.empty();
    }

    public Optional<Employee> findByEmail(String email) {
        String sql = """
                SELECT id, name, email
                FROM employees
                WHERE lower(email) = lower(?)
                """;

        try (Connection connection =
                     Database.getAdministrativeConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet resultSet = statement.executeQuery()) {
                if (resultSet.next()) {
                    return Optional.of(mapEmployee(resultSet));
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao buscar funcionário pelo e-mail.", e
            );
        }

        return Optional.empty();
    }

    public List<Employee> findAll() {
        String sql = """
                SELECT id, name, email
                FROM employees
                ORDER BY name
                """;

        List<Employee> employees = new ArrayList<>();

        try (Connection connection =
                     Database.getAdministrativeConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            while (resultSet.next()) {
                employees.add(mapEmployee(resultSet));
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao listar funcionários.", e
            );
        }

        return employees;
    }

    private Employee mapEmployee(ResultSet resultSet)
            throws SQLException {

        return new Employee(
                resultSet.getInt("id"),
                resultSet.getString("name"),
                resultSet.getString("email")
        );
    }
}
