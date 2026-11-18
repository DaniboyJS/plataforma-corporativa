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

class AuthServiceTest {

    @TempDir
    Path tempDir;

    private AuthService authService;
    private EmployeeRepository employeeRepository;
    private UserRepository userRepository;

    private String previousDatabasePath;
    private String previousAdministrativeDatabasePath;

    private static final String EMAIL = "teste@empresa.com";
    private static final String PASSWORD = "SenhaTeste123";

    @BeforeEach
    void setUp() throws SQLException {

        previousDatabasePath =
                System.getProperty("plataforma.db.path");

        previousAdministrativeDatabasePath =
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

        authService = new AuthService(
                userRepository,
                employeeRepository
        );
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

    @AfterEach
    void tearDown() {

        restoreProperty(
                "plataforma.db.path",
                previousDatabasePath
        );

        restoreProperty(
                "plataforma.empresa.db.path",
                previousAdministrativeDatabasePath
        );
    }

    private void restoreProperty(String property, String previousValue) {

        if (previousValue == null) {
            System.clearProperty(property);
        } else {
            System.setProperty(property, previousValue);
        }
    }

    // ==========================================
    // PRIMEIRO ACESSO
    // ==========================================

    @Test
    void shouldCreateAccountOnFirstAccess() throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Primeiro Acesso",
                EMAIL
        );

        authService.firstAccess(
                EMAIL,
                PASSWORD,
                PASSWORD
        );

        User user = authService.authenticate(EMAIL, PASSWORD);

        assertNotNull(user);

        assertEquals(
                employee.getId(),
                user.getEmployee().getId()
        );

        assertEquals(
                "Funcionario Primeiro Acesso",
                user.getEmployee().getName()
        );

        assertEquals(Role.FUNCIONARIO, user.getRole());

        assertEquals(1, countEmployees());
        assertEquals(1, countUsers());
    }

    @Test
    void shouldRejectInvalidEmailOnFirstAccess() throws SQLException {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        "email-invalido",
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectBlankEmailOnFirstAccess() throws SQLException {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        "   ",
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectNullEmailOnFirstAccess() throws SQLException {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        null,
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectDifferentPasswordsOnFirstAccess()
            throws SQLException {

        createEmployee("Funcionario Teste", EMAIL);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        EMAIL,
                        PASSWORD,
                        "OutraSenha123"
                )
        );

        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectShortPasswordOnFirstAccess()
            throws SQLException {

        createEmployee("Funcionario Teste", EMAIL);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        EMAIL,
                        "1234567",
                        "1234567"
                )
        );

        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectNullPasswordOnFirstAccess()
            throws SQLException {

        createEmployee("Funcionario Teste", EMAIL);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        EMAIL,
                        null,
                        null
                )
        );

        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectUnknownEmployeeOnFirstAccess()
            throws SQLException {

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        EMAIL,
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(0, countEmployees());
        assertEquals(0, countUsers());
    }

    @Test
    void shouldRejectEmployeeWhoAlreadyHasAnAccount()
            throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Teste",
                EMAIL
        );

        createAccount(employee, Role.FUNCIONARIO);

        assertThrows(
                IllegalArgumentException.class,
                () -> authService.firstAccess(
                        EMAIL,
                        PASSWORD,
                        PASSWORD
                )
        );

        assertEquals(1, countEmployees());
        assertEquals(1, countUsers());
    }

    // ==========================================
    // AUTENTICAÇÃO / LOGIN
    // ==========================================

    @Test
    void shouldAuthenticateWithValidCredentials() throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Teste",
                EMAIL
        );

        createAccount(employee, Role.FUNCIONARIO);

        User user = authService.authenticate(EMAIL, PASSWORD);

        assertNotNull(user);
        assertEquals(EMAIL, user.getEmployee().getEmail());
        assertEquals(Role.FUNCIONARIO, user.getRole());
    }

    @Test
    void shouldRejectIncorrectPassword() throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Teste",
                EMAIL
        );

        createAccount(employee, Role.FUNCIONARIO);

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
    void shouldRejectBlankPasswordOnLogin() throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Teste",
                EMAIL
        );

        createAccount(employee, Role.FUNCIONARIO);

        assertNull(
                authService.authenticate(EMAIL, "   ")
        );
    }

    @Test
    void shouldRejectNullPasswordOnLogin() throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Teste",
                EMAIL
        );

        createAccount(employee, Role.FUNCIONARIO);

        assertNull(
                authService.authenticate(EMAIL, null)
        );
    }

    @Test
    void shouldAuthenticateWithEmailContainingUppercaseLetters()
            throws SQLException {

        Employee employee = createEmployee(
                "Joao Silva",
                "joao@empresa.com"
        );

        createAccount(employee, Role.FUNCIONARIO);

        User user = authService.authenticate(
                "JOAO@EMPRESA.COM",
                PASSWORD
        );

        assertNotNull(user);
    }

    @Test
    void shouldAuthenticateWithEmailContainingWhitespace()
            throws SQLException {

        Employee employee = createEmployee(
                "Joao Silva",
                "joao@empresa.com"
        );

        createAccount(employee, Role.FUNCIONARIO);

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
    void shouldRejectEmployeeWithoutAccount() throws SQLException {

        createEmployee(
                "Funcionario Sem Conta",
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

    // ==========================================
    // PERFIS DE ACESSO
    // ==========================================

    @Test
    void shouldAuthenticateUsersWithEveryAvailableRole()
            throws SQLException {

        int index = 0;

        for (Role role : Role.values()) {

            String email = "usuario" + index + "@empresa.com";

            Employee employee = createEmployee(
                    "Usuario " + index,
                    email
            );

            createAccount(employee, role);

            User user = authService.authenticate(email, PASSWORD);

            assertNotNull(user);
            assertEquals(role, user.getRole());

            index++;
        }

        assertEquals(Role.values().length, countEmployees());
        assertEquals(Role.values().length, countUsers());
    }

    // ==========================================
    // SEGURANÇA DA SENHA
    // ==========================================

    @Test
    void shouldNotStorePlainTextPassword() throws SQLException {

        Employee employee = createEmployee(
                "Funcionario Teste",
                EMAIL
        );

        createAccount(employee, Role.FUNCIONARIO);

        String sql = """
                SELECT password_hash
                FROM users
                WHERE employee_id = ?
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setInt(1, employee.getId());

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

    private void createAccount(Employee employee, Role role) {

        userRepository.createAccount(
                employee.getId(),
                role,
                PasswordHasher.hashPassword(PASSWORD)
        );
    }

    private int countEmployees() throws SQLException {

        return countRecords(
                System.getProperty("plataforma.empresa.db.path"),
                "employees"
        );
    }

    private int countUsers() throws SQLException {

        return countRecords(
                System.getProperty("plataforma.db.path"),
                "users"
        );
    }

    private int countRecords(String databasePath, String table)
            throws SQLException {

        String sql = "SELECT COUNT(*) FROM " + table;

        try (Connection connection =
                     DriverManager.getConnection(
                             "jdbc:sqlite:" + databasePath
                     );
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet result = statement.executeQuery()) {

            assertTrue(result.next());

            return result.getInt(1);
        }
    }
}
