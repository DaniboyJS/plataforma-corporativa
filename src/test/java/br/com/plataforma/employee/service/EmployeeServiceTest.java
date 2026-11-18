
package br.com.plataforma.employee.service;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.repository.EmployeeRepository;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class EmployeeServiceTest {

    @TempDir
    Path tempDir;

    private String previousDatabasePath;
    private String previousAdministrativeDatabasePath;

    private EmployeeService employeeService;

    @BeforeEach
    void setUp() throws Exception {

        previousDatabasePath =
                System.getProperty("plataforma.db.path");

        previousAdministrativeDatabasePath =
                System.getProperty("plataforma.empresa.db.path");

        System.setProperty(
                "plataforma.db.path",
                tempDir.resolve("plataforma-test.db").toString()
        );

        System.setProperty(
                "plataforma.empresa.db.path",
                tempDir.resolve("empresa-test.db").toString()
        );

        Database.initialize();

        createAdministrativeDatabase();

        EmployeeRepository employeeRepository =
                new EmployeeRepository();

        employeeService =
                new EmployeeService(employeeRepository);
    }

    private void createAdministrativeDatabase() throws Exception {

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

        insertEmployee("João Silva", "joao@email.com");
        insertEmployee("Maria Silva", "maria@email.com");
    }

    private void insertEmployee(String name, String email)
            throws Exception {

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
                     connection.prepareStatement(sql)) {

            statement.setString(1, name);
            statement.setString(2, email);

            statement.executeUpdate();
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

    @Test
    void shouldFindEmployeeById() {

        Employee employee =
                employeeService.findEmployeeById(1);

        assertNotNull(employee);
        assertEquals(1, employee.getId());
        assertEquals("João Silva", employee.getName());
        assertEquals("joao@email.com", employee.getEmail());
    }

    @Test
    void shouldRejectSearchByNonexistentId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.findEmployeeById(999)
        );
    }

    @Test
    void shouldFindEmployeeByEmail() {

        Employee employee =
                employeeService.findEmployeeByEmail(
                        "joao@email.com"
                );

        assertEquals("João Silva", employee.getName());
        assertEquals("joao@email.com", employee.getEmail());
    }

    @Test
    void shouldNormalizeEmailWhenSearching() {

        Employee employee =
                employeeService.findEmployeeByEmail(
                        "  JOAO@EMAIL.COM  "
                );

        assertEquals("João Silva", employee.getName());
        assertEquals("joao@email.com", employee.getEmail());
    }

    @Test
    void shouldRejectSearchByNonexistentEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.findEmployeeByEmail(
                        "inexistente@email.com"
                )
        );
    }

    @Test
    void shouldRejectNullEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.findEmployeeByEmail(null)
        );
    }

    @Test
    void shouldRejectBlankEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.findEmployeeByEmail("   ")
        );
    }

    @Test
    void shouldRejectInvalidEmail() {

        assertThrows(
                IllegalArgumentException.class,
                () -> employeeService.findEmployeeByEmail(
                        "email-invalido"
                )
        );
    }

    @Test
    void shouldListAllEmployees() {

        List<Employee> employees =
                employeeService.findAllEmployees();

        assertEquals(2, employees.size());
    }

    @Test
    void shouldReturnEmployeesOrderedByName() {

        List<Employee> employees =
                employeeService.findAllEmployees();

        assertEquals("João Silva", employees.get(0).getName());
        assertEquals("Maria Silva", employees.get(1).getName());
    }
}
