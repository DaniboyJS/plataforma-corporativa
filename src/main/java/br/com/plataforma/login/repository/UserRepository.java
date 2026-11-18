package br.com.plataforma.login.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.login.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.Optional;

public class UserRepository {

    private final EmployeeRepository employeeRepository;

    public UserRepository() {
        this.employeeRepository = new EmployeeRepository();
    }

    public UserRepository(EmployeeRepository employeeRepository) {
        this.employeeRepository = employeeRepository;
    }

    public User findByEmail(String email) {

        Optional<Employee> employeeOptional =
                employeeRepository.findByEmail(email);

        if (employeeOptional.isEmpty()) {
            return null;
        }

        Employee employee = employeeOptional.get();

        String sql = """
                SELECT
                    id,
                    password_hash,
                    role
                FROM users
                WHERE employee_id = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, employee.getId());

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {
                    return new User(
                            result.getInt("id"),
                            employee,
                            result.getString("password_hash"),
                            Role.valueOf(result.getString("role"))
                    );
                }
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao buscar usuário pelo e-mail.", e
            );
        }

        return null;
    }

    public boolean emailExists(String email) {
        return employeeRepository.findByEmail(email).isPresent();
    }

    public void createAccount(
            int employeeId,
            Role role,
            String passwordHash
    ) {

        String sql = """
                INSERT INTO users (
                    employee_id,
                    password_hash,
                    role
                )
                VALUES (?, ?, ?)
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);
            statement.setString(2, passwordHash);
            statement.setString(3, role.name());

            statement.executeUpdate();

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao criar conta de acesso.", e
            );
        }
    }

    public boolean updatePasswordHash(
            String email,
            String passwordHash
    ) {

        Optional<Employee> employeeOptional =
                employeeRepository.findByEmail(email);

        if (employeeOptional.isEmpty()) {
            return false;
        }

        int employeeId = employeeOptional.get().getId();

        String sql = """
                UPDATE users
                SET password_hash = ?
                WHERE employee_id = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, passwordHash);
            statement.setInt(2, employeeId);

            return statement.executeUpdate() == 1;

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao atualizar senha do usuário.", e
            );
        }
    }

    public boolean accountExists(int employeeId) {

        String sql = """
                SELECT 1
                FROM users
                WHERE employee_id = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, employeeId);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao verificar conta de acesso.", e
            );
        }
    }
}
