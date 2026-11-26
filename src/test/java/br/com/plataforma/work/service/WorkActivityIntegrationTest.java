package br.com.plataforma.work.service;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.database.Database;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.service.ActivityService;
import br.com.plataforma.team.service.TeamService;
import br.com.plataforma.work.model.Work;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.Statement;
import java.time.LocalDate;

import static org.junit.jupiter.api.Assertions.*;

class WorkActivityIntegrationTest {

    @TempDir
    Path tempDir;

    private String previousDatabasePath;
    private String previousAdministrativeDatabasePath;

    private TeamService teamService;
    private WorkService workService;
    private ActivityService activityService;

    private final int managerId = 1;
    private final int employeeId = 2;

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

        EmployeeService employeeService =
                new EmployeeService(employeeRepository);

        ServiceContainer container =
                new ServiceContainer(employeeService);

        teamService = container.getTeamService();
        workService = container.getWorkService();
        activityService = container.getActivityService();
    }

    private void createAdministrativeDatabase()
            throws Exception {

        String databasePath =
                System.getProperty(
                        "plataforma.empresa.db.path"
                );

        try (Connection connection =
                     DriverManager.getConnection(
                             "jdbc:sqlite:" + databasePath
                     );
             Statement statement =
                     connection.createStatement()) {

            statement.execute("""
                    CREATE TABLE IF NOT EXISTS employees (
                        id INTEGER PRIMARY KEY AUTOINCREMENT,
                        name TEXT NOT NULL,
                        email TEXT NOT NULL UNIQUE
                    )
                    """);
        }

        insertEmployee(
                "João Silva",
                "joao@email.com"
        );

        insertEmployee(
                "Maria Silva",
                "maria@email.com"
        );
    }

    private void insertEmployee(
            String name,
            String email
    ) throws Exception {

        String databasePath =
                System.getProperty(
                        "plataforma.empresa.db.path"
                );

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

    @Test
    void shouldManageWorkActivitiesAndProgress() throws Exception{

        // 1. Criar equipe
        var team = teamService.createTeam(
                "Equipe de Desenvolvimento",
                "Equipe de teste",
                managerId
        );

        assertNotNull(team);
        assertTrue(team.getId() > 0);

        // 2. Adicionar funcionário à equipe
        teamService.addEmployeeToTeam(
                team.getId(),
                employeeId
        );

        assertTrue(
                teamService.isEmployeeInTeam(
                        team.getId(),
                        employeeId
                )
        );

        // 3. Criar trabalho
        LocalDate startDate = LocalDate.now();
        LocalDate deadline = startDate.plusDays(30);

        Work work = workService.createWork(
                "Sistema de Testes",
                "Trabalho criado durante teste integrado",
                team.getId(),
                managerId,
                startDate,
                deadline
        );

        assertNotNull(work);
        assertEquals(
                Work.Status.PLANEJADO,
                work.getStatus()
        );

        // 4. Criar atividades
        Activity activity1 =
                activityService.createActivity(
                        work.getId(),
                        "Implementar autenticação",
                        "Desenvolver módulo de autenticação",
                        startDate.plusDays(10),
                        managerId
                );

        Activity activity2 =
                activityService.createActivity(
                        work.getId(),
                        "Implementar banco de dados",
                        "Desenvolver persistência",
                        startDate.plusDays(20),
                        managerId
                );

        assertNotNull(activity1);
        assertNotNull(activity2);

        // 5. Atribuir atividades à funcionária
        activityService.assignEmployee(
                activity1.getId(),
                employeeId,
                managerId
        );

        activityService.assignEmployee(
                activity2.getId(),
                employeeId,
                managerId
        );

        // 6. Maria conclui a primeira atividade
        activityService.updateStatusByEmployee(
                activity1.getId(),
                employeeId,
                Activity.Status.CONCLUIDA
        );

        // 7. Verificar progresso de 50%
        double progress =
                workService.calculateProgress(
                        work.getId()
                );

        assertEquals(
                50.0,
                progress,
                0.001
        );

        Work updatedWork =
                workService.findWorkById(
                        work.getId()
                );

        assertEquals(
                Work.Status.EM_ANDAMENTO,
                updatedWork.getStatus()
        );

        // 8. Maria conclui a segunda atividade
        activityService.updateStatusByEmployee(
                activity2.getId(),
                employeeId,
                Activity.Status.CONCLUIDA
        );

        // 9. Verificar progresso de 100%
        progress =
                workService.calculateProgress(
                        work.getId()
                );

        assertEquals(
                100.0,
                progress,
                0.001
        );

        updatedWork =
                workService.findWorkById(
                        work.getId()
                );

        assertEquals(
                Work.Status.CONCLUIDO,
                updatedWork.getStatus()
        );
    }
}
