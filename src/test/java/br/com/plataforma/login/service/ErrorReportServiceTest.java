
package br.com.plataforma.login.service;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.errorreport.repository.ErrorReportRepository;
import br.com.plataforma.errorreport.service.ErrorReportService;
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

class ErrorReportServiceTest {

    @TempDir
    Path tempDir;

    private String previousDatabasePath;
    private String previousAdministrativeDatabasePath;

    private String databasePath;
    private String administrativeDatabasePath;

    private ErrorReportService errorReportService;

    private static final String EMPLOYEE_NAME = "João Silva";
    private static final String EMPLOYEE_EMAIL = "joao@empresa.com";

    @BeforeEach
    void setUp() throws SQLException {

        previousDatabasePath =
                System.getProperty("plataforma.db.path");

        previousAdministrativeDatabasePath =
                System.getProperty("plataforma.empresa.db.path");

        databasePath =
                tempDir.resolve("plataforma_test.db").toString();

        administrativeDatabasePath =
                tempDir.resolve("empresa_test.db").toString();

        System.setProperty(
                "plataforma.db.path",
                databasePath
        );

        System.setProperty(
                "plataforma.empresa.db.path",
                administrativeDatabasePath
        );

        Database.initialize();

        createAdministrativeDatabase();
        createErrorReportsTable();

        insertEmployee();

        EmployeeRepository employeeRepository =
                new EmployeeRepository();

        UserRepository userRepository =
                new UserRepository(employeeRepository);

        ErrorReportRepository errorReportRepository =
                new ErrorReportRepository();

        errorReportService = new ErrorReportService(
                errorReportRepository,
                userRepository
        );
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

    private void restoreProperty(
            String property,
            String previousValue
    ) {

        if (previousValue == null) {
            System.clearProperty(property);
        } else {
            System.setProperty(property, previousValue);
        }
    }

    private void createAdministrativeDatabase() throws SQLException {

        String sql = """
                CREATE TABLE IF NOT EXISTS employees (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    name TEXT NOT NULL,
                    email TEXT NOT NULL UNIQUE
                )
                """;

        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + administrativeDatabasePath);
             Statement statement = connection.createStatement()) {

            statement.execute(sql);
        }
    }

    private void createErrorReportsTable() throws SQLException {

        String sql = """
                CREATE TABLE IF NOT EXISTS error_reports (
                    id INTEGER PRIMARY KEY AUTOINCREMENT,
                    employee_id INTEGER NOT NULL,
                    reporter_name TEXT NOT NULL,
                    description TEXT NOT NULL,
                    created_at TEXT NOT NULL
                )
                """;

        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement()) {

            statement.execute(sql);
        }
    }

    private void insertEmployee() throws SQLException {

        String sql = """
                INSERT INTO employees (name, email)
                VALUES (?, ?)
                """;

        try (Connection connection = DriverManager.getConnection(
                "jdbc:sqlite:" + administrativeDatabasePath);
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, EMPLOYEE_NAME);
            statement.setString(2, EMPLOYEE_EMAIL);

            statement.executeUpdate();
        }
    }

    private int countReports() throws SQLException {

        String sql = "SELECT COUNT(*) FROM error_reports";

        try (Connection connection = Database.getConnection();
             Statement statement = connection.createStatement();
             ResultSet resultSet = statement.executeQuery(sql)) {

            return resultSet.getInt(1);
        }
    }

    @Test
    void shouldSaveTrimmedInformation() throws SQLException {

        errorReportService.submitReport(
                "  João Silva  ",
                "  joao@empresa.com  ",
                "  O sistema apresentou um erro.  "
        );

        assertEquals(1, countReports());
    }

    @Test
    void shouldRejectInvalidEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> errorReportService.submitReport(
                        EMPLOYEE_NAME,
                        "email-invalido",
                        "Descrição do erro"
                )
        );
    }

    @Test
    void shouldRejectBlankName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> errorReportService.submitReport(
                        "   ",
                        EMPLOYEE_EMAIL,
                        "Descrição do erro"
                )
        );
    }

    @Test
    void shouldSubmitReportSuccessfully() throws SQLException {

        errorReportService.submitReport(
                EMPLOYEE_NAME,
                EMPLOYEE_EMAIL,
                "O botão de login não está funcionando."
        );

        assertEquals(1, countReports());
    }

    @Test
    void shouldRejectBlankDescription() {

        assertThrows(
                IllegalArgumentException.class,
                () -> errorReportService.submitReport(
                        EMPLOYEE_NAME,
                        EMPLOYEE_EMAIL,
                        "   "
                )
        );
    }

    @Test
    void shouldRejectUnregisteredEmail() throws SQLException {

        assertThrows(
                IllegalArgumentException.class,
                () -> errorReportService.submitReport(
                        "Pessoa desconhecida",
                        "desconhecido@empresa.com",
                        "Descrição do erro"
                )
        );

        assertEquals(0, countReports());
    }
}
