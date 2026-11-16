
package br.com.plataforma;

import br.com.plataforma.database.Database;
import br.com.plataforma.errorreport.model.ErrorReport;
import br.com.plataforma.errorreport.repository.ErrorReportRepository;
import br.com.plataforma.errorreport.service.ErrorReportService;
import br.com.plataforma.login.repository.UserRepository;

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

class ErrorReportServiceTest {

    @TempDir
    Path tempDir;

    private String previousDatabasePath;
    private ErrorReportService service;

    private static final String EMPLOYEE_EMAIL =
            "funcionario@empresa.com";

    @BeforeEach
    void setUp() throws SQLException {

        previousDatabasePath =
                System.getProperty("plataforma.db.path");

        System.setProperty(
                "plataforma.db.path",
                tempDir.resolve("test.db").toString()
        );

        Database.initialize();

        // Cadastra um funcionário sem criar uma conta de acesso.
        insertEmployee(EMPLOYEE_EMAIL);

        ErrorReportRepository reportRepository =
                new ErrorReportRepository();

        UserRepository userRepository =
                new UserRepository();

        service = new ErrorReportService(
                reportRepository,
                userRepository
        );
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

    @Test
    void shouldSubmitReportSuccessfully() {

        ErrorReport report = service.submitReport(
                "Funcionário Teste",
                EMPLOYEE_EMAIL,
                "O sistema apresentou um erro ao salvar."
        );

        assertNotNull(report);
        assertTrue(report.getId() > 0);
        assertEquals("Funcionário Teste", report.getReporterName());
        assertEquals(EMPLOYEE_EMAIL, report.getReporterEmail());

        assertEquals(
                "O sistema apresentou um erro ao salvar.",
                report.getDescription()
        );

        assertEquals(1, countReports());
    }

    @Test
    void shouldRejectUnregisteredEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.submitReport(
                        "Funcionário Teste",
                        "desconhecido@empresa.com",
                        "Descrição do problema."
                )
        );

        assertEquals(0, countReports());
    }

    @Test
    void shouldRejectInvalidEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.submitReport(
                        "Funcionário Teste",
                        "email-invalido",
                        "Descrição do problema."
                )
        );

        assertEquals(0, countReports());
    }

    @Test
    void shouldRejectBlankName() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.submitReport(
                        "   ",
                        EMPLOYEE_EMAIL,
                        "Descrição do problema."
                )
        );

        assertEquals(0, countReports());
    }

    @Test
    void shouldRejectBlankDescription() {

        assertThrows(
                IllegalArgumentException.class,
                () -> service.submitReport(
                        "Funcionário Teste",
                        EMPLOYEE_EMAIL,
                        "   "
                )
        );

        assertEquals(0, countReports());
    }

    @Test
    void shouldSaveTrimmedInformation() {

        ErrorReport report = service.submitReport(
                "  Funcionário Teste  ",
                " FUNCIONARIO@EMPRESA.COM ",
                "  Erro ao acessar o sistema.  "
        );

        assertEquals("Funcionário Teste", report.getReporterName());
        assertEquals(EMPLOYEE_EMAIL, report.getReporterEmail());

        assertEquals(
                "Erro ao acessar o sistema.",
                report.getDescription()
        );
    }

    private void insertEmployee(String email) throws SQLException {

        String sql = """
                INSERT INTO employees (
                    name, email, role, employment_status
                ) VALUES (?, ?, ?, ?)
                """;

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql)) {

            statement.setString(1, "Funcionário Teste");
            statement.setString(2, email);
            statement.setString(3, "FUNCIONARIO");
            statement.setString(4, "ATIVO");

            statement.executeUpdate();
        }
    }

    private int countReports() {

        String sql = "SELECT COUNT(*) FROM error_reports";

        try (Connection connection = Database.getConnection();
             PreparedStatement statement =
                     connection.prepareStatement(sql);
             ResultSet resultSet = statement.executeQuery()) {

            if (resultSet.next()) {
                return resultSet.getInt(1);
            }

            throw new SQLException(
                    "Não foi possível contar os relatos."
            );

        } catch (SQLException e) {
            throw new RuntimeException(e);
        }
    }
}
