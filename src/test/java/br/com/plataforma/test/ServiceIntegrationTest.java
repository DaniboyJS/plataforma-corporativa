package br.com.plataforma.test;

import static org.junit.jupiter.api.Assertions.*;

import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.work.model.Work;

class ServiceIntegrationTest {

    @TempDir
    Path tempDir;

    private TestDatabaseSupport testDatabase;
    private ServiceContainer services;

    @BeforeEach
    void setUp() throws Exception {

        testDatabase = TestDatabaseSupport.create(tempDir);

        EmployeeService employeeService = new EmployeeService(
                new EmployeeRepository()
        );

        services = new ServiceContainer(employeeService);

        var team = services.getTeamService().createTeam(
                "Equipe de Teste",
                "Equipe criada exclusivamente para o teste",
                1
        );

        services.getTeamService().addEmployeeToTeam(team.getId(), 2);
    }

    @AfterEach
    void tearDown() {
        if (testDatabase != null) {
            testDatabase.close();
        }
    }

    @Test
    void testIntegracaoCompleta() throws Exception {

        // =====================================================
        // 1. BUSCAR UMA EQUIPE EXISTENTE
        // =====================================================

        List<Team> teams = services.getTeamService()
                .findAllTeams();

        assertNotNull(teams);

        assertFalse(
                teams.isEmpty(),
                "Não existem equipes cadastradas no banco"
        );

        Team team = teams.get(0);

        int teamId = team.getId();
        int managerId = team.getManagerEmployeeId();

        // =====================================================
        // 2. VERIFICAR GESTOR
        // =====================================================

        var manager = services.getEmployeeService()
                .findEmployeeById(managerId);

        assertNotNull(manager, "Gestor da equipe não encontrado");

        // =====================================================
        // 3. VERIFICAR EQUIPE E MEMBROS
        // =====================================================

        Team foundTeam = services.getTeamService()
                .findTeamById(teamId);

        assertNotNull(foundTeam);

        assertEquals(
                managerId,
                foundTeam.getManagerEmployeeId()
        );

        var members = services.getTeamService()
                .findTeamMembers(teamId);

        assertNotNull(members);

        // =====================================================
        // 4. CRIAR TRABALHO
        // =====================================================

        Work work = services.getWorkService()
                .createWork(
                        "Teste de integração JUnit",
                        "Trabalho criado automaticamente pelo teste",
                        teamId,
                        managerId,
                        LocalDate.now(),
                        LocalDate.now().plusDays(7)
                );

        assertNotNull(work);

        assertTrue(work.getId() > 0);

        assertEquals(
                "Teste de integração JUnit",
                work.getTitle()
        );

        // =====================================================
        // 5. CRIAR ATIVIDADE
        // =====================================================

        Activity activity = services.getActivityService()
                .createActivity(
                        work.getId(),
                        "Atividade de integração",
                        "Atividade criada pelo teste JUnit",
                        LocalDate.now().plusDays(3),
                        managerId
                );

        assertNotNull(activity);

        assertTrue(activity.getId() > 0);

        assertEquals(
                Activity.Status.PENDENTE,
                activity.getStatus()
        );

        assertEquals(
                work.getId(),
                activity.getWorkId()
        );

        // =====================================================
        // 6. VERIFICAR PROGRESSO INICIAL
        // =====================================================

        double initialProgress = services.getWorkService()
                .calculateProgress(work.getId());

        assertEquals(
                0.0,
                initialProgress,
                0.01
        );

        // =====================================================
        // 7. ALTERAR STATUS PARA EM ANDAMENTO
        // =====================================================

        Activity inProgress = services.getActivityService()
                .updateStatusByManager(
                        activity.getId(),
                        managerId,
                        Activity.Status.EM_ANDAMENTO
                );

        assertEquals(
                Activity.Status.EM_ANDAMENTO,
                inProgress.getStatus()
        );

        // =====================================================
        // 8. CONCLUIR ATIVIDADE
        // =====================================================

        Activity completed = services.getActivityService()
                .updateStatusByManager(
                        activity.getId(),
                        managerId,
                        Activity.Status.CONCLUIDA
                );

        assertEquals(
                Activity.Status.CONCLUIDA,
                completed.getStatus()
        );

        // =====================================================
        // 9. VERIFICAR PROGRESSO FINAL
        // =====================================================

        double finalProgress = services.getWorkService()
                .calculateProgress(work.getId());

        assertEquals(
                100.0,
                finalProgress,
                0.01
        );

        // =====================================================
        // 10. VERIFICAR PERSISTÊNCIA
        // =====================================================

        Activity persisted = services.getActivityService()
                .findActivityById(activity.getId());

        assertNotNull(persisted);

        assertEquals(
                Activity.Status.CONCLUIDA,
                persisted.getStatus()
        );

        // =====================================================
        // 11. IMPEDIR REABERTURA
        // =====================================================

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getActivityService()
                        .updateStatusByManager(
                                activity.getId(),
                                managerId,
                                Activity.Status.PENDENTE
                        )
        );

        // =====================================================
        // 12. CONFIRMAR ESTADO FINAL
        // =====================================================

        Activity finalActivity = services.getActivityService()
                .findActivityById(activity.getId());

        assertEquals(
                Activity.Status.CONCLUIDA,
                finalActivity.getStatus()
        );
    }
}