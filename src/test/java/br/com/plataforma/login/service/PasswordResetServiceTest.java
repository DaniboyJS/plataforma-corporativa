package br.com.plataforma.login.service;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;

import static org.junit.jupiter.api.Assertions.*;

class PasswordResetServiceTest {

    @TempDir
    Path tempDir;

    private String previousDbPath;
    private String previousAdministrativeDbPath;

    private EmployeeRepository employeeRepository;
    private UserRepository userRepository;
    private PasswordResetService passwordResetService;

    private final String email = "teste@empresa.com";
    private final String oldPassword = "SenhaAntiga123";

    @BeforeEach
    void setUp() throws SQLException {

        previousDbPath =
                System.getProperty("plataforma.db.path");

        previousAdministrativeDbPath =
                System.getProperty("plataforma.empresa.db.path");

        System.setProperty(
                "plataforma.db.path",
                tempDir.resolve("plataforma_test.db").toString()
        );

        System.setProperty(
                "plataforma.empresa.db.path",
                tempDir.resolve("empresa_test.db").toString()
        );

        Database.initialize();

        createAdministrativeDatabase();

        employeeRepository = new EmployeeRepository();
        userRepository = new UserRepository(employeeRepository);

        Employee employee = createEmployee(
                "Usuario Teste",
                email
        );

        userRepository.createAccount(
                employee.getId(),
                Role.FUNCIONARIO,
                PasswordHasher.hashPassword(oldPassword)
        );

        passwordResetService =
                new PasswordResetService(userRepository);
    }

    private void createAdministrativeDatabase() throws SQLException {

        String databasePath =
                System.getProperty("plataforma.empresa.db.path");

        try (Connection connection =
                     DriverManager.getConnection(
                             "jdbc:sqlite:" + databasePath
                     );
             Statement statement = connection.createStatement()) {

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS employees (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        email TEXT NOT NULL UNIQUE
                    )
                    """);
        }
    }

    private Employee createEmployee(String name, String email)
            throws SQLException {

        String databasePath =
                System.getProperty("plataforma.empresa.db.path");

        String sql = """
                INSERT INTO employees (name, email)
                VALUES (?, ?)
                """;

        try (Connection connection =
                     DriverManager.getConnection(
                             "jdbc:sqlite:" + databasePath
                     );
             PreparedStatement statement =
                     connection.prepareStatement(
                             sql,
                             Statement.RETURN_GENERATED_KEYS
                     )) {

            statement.setString(1, name);
            statement.setString(2, email);
            statement.executeUpdate();

            try (ResultSet keys = statement.getGeneratedKeys()) {

                if (keys.next()) {
                    return new Employee(
                            keys.getInt(1),
                            name,
                            email
                    );
                }
            }
        }

        throw new SQLException(
                "Não foi possível obter o ID do funcionário criado."
        );
    }

    @AfterEach
    void tearDown() {

        restoreProperty(
                "plataforma.db.path",
                previousDbPath
        );

        restoreProperty(
                "plataforma.empresa.db.path",
                previousAdministrativeDbPath
        );
    }

    private void restoreProperty(String property, String previousValue) {

        if (previousValue == null) {
            System.clearProperty(property);
        } else {
            System.setProperty(property, previousValue);
        }
    }

    @Test
    void shouldGenerateSixDigitCode() {

        String code = passwordResetService.requestCode(email);

        assertNotNull(code);
        assertTrue(code.matches("\\d{6}"));
    }

    @Test
    void shouldRejectUnknownEmail() {

        String code = passwordResetService.requestCode(
                "inexistente@empresa.com"
        );

        assertNull(code);
    }

    @Test
    void shouldAcceptCorrectCode() {

        String code = passwordResetService.requestCode(email);

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );
    }

    @Test
    void shouldRejectIncorrectCode() {

        String code = passwordResetService.requestCode(email);

        String wrongCode = code.equals("000000")
                ? "000001"
                : "000000";

        assertFalse(
                passwordResetService.verifyCode(email, wrongCode)
        );

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );
    }

    @Test
    void shouldBlockAfterFiveIncorrectAttempts() {

        String code = passwordResetService.requestCode(email);

        String wrongCode = code.equals("000000")
                ? "000001"
                : "000000";

        for (int i = 0; i < 5; i++) {
            assertFalse(
                    passwordResetService.verifyCode(email, wrongCode)
            );
        }

        assertFalse(
                passwordResetService.verifyCode(email, code)
        );
    }

    @Test
    void shouldNotResetPasswordWithoutVerifiedCode() {

        String result = passwordResetService.requestCode(email);

        assertNotNull(result);

        assertFalse(
                passwordResetService.resetPassword(
                        email,
                        "NovaSenha123",
                        "NovaSenha123"
                )
        );
    }

    @Test
    void shouldRejectDifferentPasswords() {

        String code = passwordResetService.requestCode(email);

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );

        assertFalse(
                passwordResetService.resetPassword(
                        email,
                        "NovaSenha123",
                        "SenhaDiferente123"
                )
        );
    }

    @Test
    void shouldResetPasswordSuccessfully() {

        String code = passwordResetService.requestCode(email);

        assertTrue(
                passwordResetService.verifyCode(email, code)
        );

        boolean result = passwordResetService.resetPassword(
                email,
                "NovaSenha123",
                "NovaSenha123"
        );

        assertTrue(result);

        User updatedUser = userRepository.findByEmail(email);

        assertNotNull(updatedUser);

        assertTrue(
                PasswordHasher.verify(
                        "NovaSenha123",
                        updatedUser.getPasswordHash()
                )
        );

        assertFalse(
                PasswordHasher.verify(
                        oldPassword,
                        updatedUser.getPasswordHash()
                )
        );
    }
}
