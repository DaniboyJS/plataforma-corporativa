package br.com.plataforma;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.service.AuthService;
import br.com.plataforma.login.service.PasswordHasher;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;

import static org.junit.jupiter.api.Assertions.*;

class AuthServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private String previousDatabasePath;

    private static final String EMAIL = "teste@empresa.com";
    private static final String PASSWORD = "SenhaTeste123";

    @BeforeEach
    void setUp() {

        previousDatabasePath =
                System.getProperty("plataforma.db.path");

        Path databasePath =
                tempDir.resolve("plataforma_test.db");

        System.setProperty(
                "plataforma.db.path",
                databasePath.toString()
        );

        Database.initialize();

        UserRepository userRepository = new UserRepository();
        authService = new AuthService(userRepository);
    }

    @AfterEach
    void tearDown() {

        if (previousDatabasePath == null) {
            System.clearProperty("plataforma.db.path");
        } else {
            System.setProperty(
                    "plataforma.db.path",
                    previousDatabasePath
            );
        }
    }

    // ==========================================
    // CADASTRO DE FUNCIONÁRIOS
    // ==========================================

    @Test
    void shouldRegisterEmployeeSuccessfully() {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        assertEquals(1, countEmployees());
        assertEquals(1, countUsers());
    }

    @Test
    void shouldRegisterEmployeeWithEveryAvailableRole() {

        int index = 0;

        for (Role role : Role.values()) {

            String email = "funcionario" + index + "@empresa.com";

            authService.registerEmployee(
                    "Funcionario " + index,
                    email,
                    role,
                    PASSWORD
            );

            User user = authService.authenticate(email, PASSWORD);

            assertNotNull(user);
            assertEquals(role, user.getEmployee().getRole());

            index++;
        }

        assertEquals(Role.values().length, countEmployees());
        assertEquals(Role.values().length, countUsers());
    }

    @Test
    void shouldRejectInvalidEmailWhenRegistering() {

        String[] invalidEmails = {
                "email",
                "email.com",
                "@empresa.com",
                "teste@",
                "teste@empresa",
                "teste empresa@empresa.com"
        };

        for (String invalidEmail : invalidEmails) {

            assertThrows(
                    IllegalArgumentException.class,
                    () -> authService.registerEmployee(
                            "Funcionario Teste",
                            invalidEmail,
                            Role.FUNCIONARIO,
                            PASSWORD
                    )
            );
        }

        assertEquals(0, countEmployees());
        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectBlankEmailWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "Funcionario Teste",
                        "   ",
                        Role.FUNCIONARIO,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectNullEmailWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "Funcionario Teste",
                        null,
                        Role.FUNCIONARIO,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectDuplicateEmailRegardlessOfCase() {

        authService.registerEmployee(
                "João Silva",
                "Joao@Empresa.com",
                Role.FUNCIONARIO,
                PASSWORD
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "Maria Silva",
                        "JOAO@EMPRESA.COM",
                        Role.FUNCIONARIO,
                        PASSWORD
                )
        );

        assertEquals(1, countEmployees());
        assertEquals(1, countUsers());
    }

    @Test
    void shouldRejectBlankNameWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "   ",
                        EMAIL,
                        Role.FUNCIONARIO,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectNullNameWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        null,
                        EMAIL,
                        Role.FUNCIONARIO,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectShortPasswordWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "Funcionario Teste",
                        EMAIL,
                        Role.FUNCIONARIO,
                        "1234567"
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectNullPasswordWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "Funcionario Teste",
                        EMAIL,
                        Role.FUNCIONARIO,
                        null
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectNullRoleWhenRegistering() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.registerEmployee(
                        "Funcionario Teste",
                        EMAIL,
                        null,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    // ==========================================
    // NORMALIZAÇÃO DE E-MAIL
    // ==========================================

    @Test
    void shouldNormalizeEmailWhenRegisteringEmployee() {

        authService.registerEmployee(
                "João Silva",
                "Joao@Empresa.com",
                Role.FUNCIONARIO,
                PASSWORD
        );

        User user = authService.authenticate(
                "JOAO@EMPRESA.COM",
                PASSWORD
        );

        assertNotNull(user);
        assertEquals(
                "joao@empresa.com",
                user.getEmployee().getEmail()
        );
    }

    @Test
    void shouldNormalizeEmailWithWhitespace() {

        authService.registerEmployee(
                "João Silva",
                "  Joao@Empresa.com  ",
                Role.FUNCIONARIO,
                PASSWORD
        );

        User user = authService.authenticate(
                "  JOAO@EMPRESA.COM  ",
                PASSWORD
        );

        assertNotNull(user);
        assertEquals(
                "joao@empresa.com",
                user.getEmployee().getEmail()
        );
    }

    // ==========================================
    // PRIMEIRO ACESSO
    // ==========================================

    @Test
    void shouldCreateAccountOnFirstAccess() {

        authService.firstAccess(
                "Funcionario Primeiro Acesso",
                EMAIL,
                PASSWORD,
                PASSWORD
        );

        User user = authService.authenticate(EMAIL, PASSWORD);

        assertNotNull(user);
        assertEquals(
                "Funcionario Primeiro Acesso",
                user.getEmployee().getName()
        );
        assertEquals(
                Role.FUNCIONARIO,
                user.getEmployee().getRole()
        );

        assertEquals(1, countEmployees());
        assertEquals(1, countUsers());
    }

    @Test
    void shouldRejectInvalidEmailOnFirstAccess() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        "Funcionario Teste",
                        "email-invalido",
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectDifferentPasswordsOnFirstAccess() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        "Funcionario Teste",
                        EMAIL,
                        PASSWORD,
                        "OutraSenha123"
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectShortPasswordOnFirstAccess() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        "Funcionario Teste",
                        EMAIL,
                        "1234567",
                        "1234567"
                )
        );

        assertEquals(0, countEmployees());
    }

    @Test
    void shouldRejectExistingEmailOnFirstAccess() {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        "Outro Funcionário",
                        EMAIL,
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(1, countEmployees());
        assertEquals(1, countUsers());
    }

    @Test
    void shouldRejectBlankNameOnFirstAccess() {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        " ",
                        EMAIL,
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
    }

    // ==========================================
    // AUTENTICAÇÃO / LOGIN
    // ==========================================

    @Test
    void shouldAuthenticateWithValidCredentials() {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        User user = authService.authenticate(EMAIL, PASSWORD);

        assertNotNull(user);
        assertEquals(EMAIL, user.getEmployee().getEmail());
        assertEquals(
                Role.FUNCIONARIO,
                user.getEmployee().getRole()
        );
    }

    @Test
    void shouldRejectIncorrectPassword() {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        User user = authService.authenticate(
                EMAIL,
                "SenhaErrada123"
        );

        assertNull(user);
    }

    @Test
    void shouldRejectUnknownEmail() {

        User user = authService.authenticate(
                "inexistente@empresa.com",
                PASSWORD
        );

        assertNull(user);
    }

    @Test
    void shouldRejectBlankEmailOnLogin() {

        assertNull(
                authService.authenticate("   ", PASSWORD)
        );
    }

    @Test
    void shouldRejectNullEmailOnLogin() {

        assertNull(
                authService.authenticate(null, PASSWORD)
        );
    }

    @Test
    void shouldRejectBlankPasswordOnLogin() {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        assertNull(
                authService.authenticate(EMAIL, "   ")
        );
    }

    @Test
    void shouldRejectNullPasswordOnLogin() {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        assertNull(
                authService.authenticate(EMAIL, null)
        );
    }

    @Test
    void shouldAuthenticateWithEmailContainingUppercaseLetters() {

        authService.registerEmployee(
                "João Silva",
                "joao@empresa.com",
                Role.FUNCIONARIO,
                PASSWORD
        );

        User user = authService.authenticate(
                "JOAO@EMPRESA.COM",
                PASSWORD
        );

        assertNotNull(user);
    }

    @Test
    void shouldAuthenticateWithEmailContainingWhitespace() {

        authService.registerEmployee(
                "João Silva",
                "joao@empresa.com",
                Role.FUNCIONARIO,
                PASSWORD
        );

        User user = authService.authenticate(
                "  joao@empresa.com  ",
                PASSWORD
        );

        assertNotNull(user);
    }

    @Test
    void shouldRejectMalformedEmailOnLogin() {

        assertNull(
                authService.authenticate(
                        "email-invalido",
                        PASSWORD
                )
        );
    }

    @Test
    void shouldRejectEmployeeWithoutAccount() throws Exception {

        insertEmployeeWithoutAccount(
                "Funcionário Sem Conta",
                "semconta@empresa.com"
        );

        User user = authService.authenticate(
                "semconta@empresa.com",
                PASSWORD
        );

        assertNull(user);
        assertEquals(1, countEmployees());
        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectDeactivatedEmployee() throws Exception {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        String sql = """
                UPDATE employees
                SET employment_status = 'DESLIGADO'
                WHERE email = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, EMAIL);
            statement.executeUpdate();
        }

        User user = authService.authenticate(EMAIL, PASSWORD);

        assertNull(user);
    }

    // ==========================================
    // SEGURANÇA DA SENHA
    // ==========================================

    @Test
    void shouldNotStorePlainTextPassword() throws Exception {

        authService.registerEmployee(
                "Funcionario Teste",
                EMAIL,
                Role.FUNCIONARIO,
                PASSWORD
        );

        String sql = """
                SELECT u.password_hash
                FROM users u
                INNER JOIN employees e
                    ON u.employee_id = e.id
                WHERE e.email = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, EMAIL);

            try (ResultSet result = statement.executeQuery()) {

                assertTrue(result.next());

                String storedHash =
                        result.getString("password_hash");

                assertNotEquals(PASSWORD, storedHash);

                assertTrue(
                        PasswordHasher.verify(PASSWORD, storedHash)
                );
            }
        }
    }

    // ==========================================
    // MÉTODOS AUXILIARES
    // ==========================================

    private int countEmployees() {

        return countRecords("employees");
    }

    private int countUsers() {

        return countRecords("users");
    }

    private int countRecords(String table) {

        String sql = "SELECT COUNT(*) FROM " + table;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            assertTrue(result.next());

            return result.getInt(1);

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }

    private void insertEmployeeWithoutAccount(
            String name,
            String email
    ) throws SQLException {

        String sql = """
                INSERT INTO employees (
                    name,
                    email,
                    role,
                    employment_status
                ) VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, name);
            statement.setString(2, email);
            statement.setString(3, "FUNCIONARIO");
            statement.setString(4, "ATIVO");

            statement.executeUpdate();
        }
    }
}
