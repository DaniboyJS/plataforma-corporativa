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
import br.com.plataforma.work.model.Work;
import br.com.plataforma.activity.model.Activity;

class ServiceValidationTest {

    @TempDir
    Path tempDir;

    private TestDatabaseSupport testDatabase;
    private ServiceContainer services;

    private int managerId;
    private int teamId;
    private int unauthorizedEmployeeId;

    private Work testWork;

    @BeforeEach
    void setUp() throws Exception {

        testDatabase = TestDatabaseSupport.create(tempDir);

        EmployeeService employeeService = new EmployeeService(
                new EmployeeRepository()
        );

        services = new ServiceContainer(employeeService);

        managerId = 1;

        Team team = services.getTeamService().createTeam(
                "Equipe de Teste",
                "Equipe criada exclusivamente para o teste",
                managerId
        );

        teamId = team.getId();
        services.getTeamService().addEmployeeToTeam(teamId, 2);

        // Buscar um funcionário que não seja o gestor da equipe
        var employees = services.getEmployeeService()
                .findAllEmployees();

        unauthorizedEmployeeId = employees.stream()
                .map(employee -> employee.getId())
                .filter(id -> id != managerId)
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "É necessário possuir pelo menos dois funcionários"
                ));

        // Criar trabalho válido para os testes de atividade
        testWork = services.getWorkService()
                .createWork(
                        "Trabalho base para validação",
                        "Criado pelo ServiceValidationTest",
                        teamId,
                        managerId,
                        LocalDate.now(),
                        LocalDate.now().plusDays(10)
                );
    }

    @AfterEach
    void tearDown() {
        if (testDatabase != null) {
            testDatabase.close();
        }
    }

    // =========================================================
    // 1. GESTOR NÃO AUTORIZADO
    // =========================================================

    @Test
    void gestorNaoPodeCriarTrabalhoEmEquipeDeOutroGestor()
            throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getWorkService()
                        .createWork(
                                "Trabalho não autorizado",
                                "Teste de permissão",
                                teamId,
                                unauthorizedEmployeeId,
                                LocalDate.now(),
                                LocalDate.now().plusDays(5)
                        ),
                "Um funcionário que não gerencia a equipe não deveria criar trabalhos nela"
        );
    }

    // =========================================================
    // 2. TÍTULO DE TRABALHO VAZIO
    // =========================================================

    @Test
    void naoDeveCriarTrabalhoComTituloVazio()
            throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getWorkService()
                        .createWork(
                                "",
                                "Descrição válida",
                                teamId,
                                managerId,
                                LocalDate.now(),
                                LocalDate.now().plusDays(5)
                        ),
                "O sistema deveria rejeitar título vazio"
        );
    }

    // =========================================================
    // 3. DATA INVÁLIDA DO TRABALHO
    // =========================================================

    @Test
    void naoDeveCriarTrabalhoComPrazoAnteriorAoInicio()
            throws Exception {

        LocalDate startDate = LocalDate.now();
        LocalDate deadline = LocalDate.now().minusDays(1);

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getWorkService()
                        .createWork(
                                "Trabalho com data inválida",
                                "Teste de validação de datas",
                                teamId,
                                managerId,
                                startDate,
                                deadline
                        ),
                "O prazo não deveria ser anterior à data de início"
        );
    }

    // =========================================================
    // 4. ATIVIDADE EM TRABALHO INEXISTENTE
    // =========================================================

    @Test
    void naoDeveCriarAtividadeEmTrabalhoInexistente()
            throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getActivityService()
                        .createActivity(
                                -1,
                                "Atividade inválida",
                                "Trabalho inexistente",
                                LocalDate.now().plusDays(3),
                                managerId
                        ),
                "Não deveria permitir atividade em trabalho inexistente"
        );
    }

    // =========================================================
    // 5. TÍTULO DE ATIVIDADE VAZIO
    // =========================================================

    @Test
    void naoDeveCriarAtividadeComTituloVazio()
            throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getActivityService()
                        .createActivity(
                                testWork.getId(),
                                "",
                                "Descrição válida",
                                LocalDate.now().plusDays(3),
                                managerId
                        ),
                "O sistema deveria rejeitar título vazio de atividade"
        );
    }

    // =========================================================
    // 6. ATIVIDADE NÃO PODE TER PRAZO INVÁLIDO
    // =========================================================

    @Test
    void naoDeveCriarAtividadeComPrazoInvalido()
            throws Exception {

        assertThrows(
                IllegalArgumentException.class,
                () -> services.getActivityService()
                        .createActivity(
                                testWork.getId(),
                                "Atividade com prazo inválido",
                                "Teste de data",
                                LocalDate.now().minusDays(1),
                                managerId
                        ),
                "O sistema deveria rejeitar prazo inválido"
        );
    }
}