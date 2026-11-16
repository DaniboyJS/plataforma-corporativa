package br.com.plataforma.login.repository;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.model.EmploymentStatus;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

public class UserRepository {

    public User findByEmail(String email) {

        String sql = """
                SELECT
                    u.id AS user_id,
                    u.password_hash,
                    e.id AS employee_id,
                    e.name,
                    e.email,
                    e.role,
                    e.employment_status
                FROM users u
                INNER JOIN employees e
                    ON u.employee_id = e.id
                WHERE e.email = ?
                AND e.employment_status = 'ATIVO'
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {

                if (result.next()) {

                    Employee employee = new Employee(
                            result.getInt("employee_id"),
                            result.getString("name"),
                            result.getString("email"),
                            Role.valueOf(result.getString("role")),
                            EmploymentStatus.valueOf(
                                    result.getString("employment_status")
                            )
                    );

                    return new User(
                            result.getInt("user_id"),
                            employee,
                            result.getString("password_hash")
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

        String sql = """
                SELECT 1
                FROM employees
                WHERE email = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement = connection.prepareStatement(sql)) {

            statement.setString(1, email);

            try (ResultSet result = statement.executeQuery()) {
                return result.next();
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao verificar e-mail.", e
            );
        }
    }

    public void createAccount(
            String name,
            String email,
            Role role,
            EmploymentStatus employmentStatus,
            String passwordHash
    ) {

        String employeeSql = """
                INSERT INTO employees
                    (name, email, role, employment_status)
                VALUES (?, ?, ?, ?)
                """;

        String userSql = """
                INSERT INTO users
                    (employee_id, password_hash)
                VALUES (?, ?)
                """;

        try (Connection connection = Database.getConnection()) {

            connection.setAutoCommit(false);

            try {
                int employeeId;

                try (PreparedStatement statement =
                        connection.prepareStatement(employeeSql)) {

                    statement.setString(1, name);
                    statement.setString(2, email);
                    statement.setString(3, role.name());
                    statement.setString(4, employmentStatus.name());

                    statement.executeUpdate();
                }

                try (PreparedStatement statement =
                        connection.prepareStatement(
                                "SELECT last_insert_rowid()")) {

                    try (ResultSet result = statement.executeQuery()) {
                        result.next();
                        employeeId = result.getInt(1);
                    }
                }

                try (PreparedStatement statement =
                        connection.prepareStatement(userSql)) {

                    statement.setInt(1, employeeId);
                    statement.setString(2, passwordHash);

                    statement.executeUpdate();
                }

                connection.commit();

            } catch (SQLException e) {
                connection.rollback();
                throw e;
            }

        } catch (SQLException e) {
            throw new RuntimeException(
                    "Erro ao cadastrar funcionário e conta de acesso.", e
            );
        }
    }

	public boolean updatePasswordHash(String email, String passwordHash) {
	
	    String sql = """
	            UPDATE users
	            SET password_hash = ?
	            WHERE employee_id = (
	                SELECT id
	                FROM employees
	                WHERE email = ?
	                AND employment_status = 'ATIVO'
	            )
	            """;
	
	    try (Connection connection = Database.getConnection();
	         PreparedStatement statement = connection.prepareStatement(sql)) {
	
	        statement.setString(1, passwordHash);
	        statement.setString(2, email);
	
	        return statement.executeUpdate() == 1;
	
	    } catch (SQLException e) {
	        throw new RuntimeException(
	                "Erro ao atualizar senha do usuário.", e
	        );
	    }
	}

}
