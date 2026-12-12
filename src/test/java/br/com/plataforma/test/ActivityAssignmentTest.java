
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
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;
import br.com.plataforma.work.model.Work;
import br.com.plataforma.activity.model.Activity;

public class ActivityAssignmentTest {

    @TempDir
    Path tempDir;

    private TestDatabaseSupport testDatabase;
    private ServiceContainer services;
    private Team team;
    private int managerId;
    private int employeeId;
    private int outsiderId;

    @BeforeEach
    void setUp() throws Exception {

        testDatabase = TestDatabaseSupport.create(tempDir);

        EmployeeService employeeService =
                new EmployeeService(new EmployeeRepository());

        services = new ServiceContainer(employeeService);

        managerId = 1;
        team = services.getTeamService().createTeam(
                "Equipe de Teste",
                "Equipe criada exclusivamente para o teste",
                managerId
        );
        services.getTeamService().addEmployeeToTeam(team.getId(), 2);

        List<TeamMember> members =
                services.getTeamService().findTeamMembers(team.getId());

        assertFalse(members.isEmpty(),
                "A equipe deve possuir funcionários.");

        employeeId = members.get(0).getEmployeeId();

        List<Employee> employees =
                services.getEmployeeService().findAllEmployees();

        outsiderId = -1;

        for (Employee employee : employees) {

            int id = employee.getId();

            if (!services.getTeamService()
                    .isEmployeeInTeam(team.getId(), id)) {

                outsiderId = id;
                break;
            }
        }
    }

    @AfterEach
    void tearDown() {
        if (testDatabase != null) {
            testDatabase.close();
        }
    }

    private Activity createActivity() throws Exception {

        Work work = services.getWorkService().createWork(
                "Teste atribuição",
                "Trabalho criado automaticamente pelo teste",
                team.getId(),
                managerId,
                LocalDate.now(),
                LocalDate.now().plusDays(15)
        );

        return services.getActivityService().createActivity(
                work.getId(),
                "Atividade teste",
                "Atividade criada automaticamente",
                LocalDate.now().plusDays(7),
                managerId
        );
    }

    @Test
    void gestorDeveConseguirAtribuirFuncionarioDaEquipe()
            throws Exception {

        Activity activity = createActivity();

        assertDoesNotThrow(() ->
                services.getActivityService().assignEmployee(
                        activity.getId(),
                        employeeId,
                        managerId
                )
        );
    }

    @Test
    void naoDevePermitirAtribuirFuncionarioDeOutraEquipe()
            throws Exception {

        if (outsiderId == -1) {
            System.out.println(
                    "Teste ignorado: não existe funcionário fora da equipe."
            );
            return;
        }

        Activity activity = createActivity();

        assertThrows(IllegalArgumentException.class, () ->
                services.getActivityService().assignEmployee(
                        activity.getId(),
                        outsiderId,
                        managerId
                )
        );
    }

    @Test
    void naoDevePermitirAtribuicaoDuplicada()
            throws Exception {

        Activity activity = createActivity();

        services.getActivityService().assignEmployee(
                activity.getId(),
                employeeId,
                managerId
        );

        assertThrows(IllegalArgumentException.class, () ->
                services.getActivityService().assignEmployee(
                        activity.getId(),
                        employeeId,
                        managerId
                )
        );
    }

    @Test
    void funcionarioNaoAtribuidoNaoPodeAlterarStatus()
            throws Exception {

        if (outsiderId == -1) {
            System.out.println(
                    "Teste ignorado: não existe funcionário fora da equipe."
            );
            return;
        }

        Activity activity = createActivity();

        assertThrows(IllegalArgumentException.class, () ->
                services.getActivityService().updateStatusByEmployee(
                        activity.getId(),
                        outsiderId,
                        Activity.Status.EM_ANDAMENTO
                )
        );
    }

    @Test
    void funcionarioAtribuidoPodeIniciarAtividade()
            throws Exception {

        Activity activity = createActivity();

        services.getActivityService().assignEmployee(
                activity.getId(),
                employeeId,
                managerId
        );

        assertDoesNotThrow(() ->
                services.getActivityService().updateStatusByEmployee(
                        activity.getId(),
                        employeeId,
                        Activity.Status.EM_ANDAMENTO
                )
        );
    }

    @Test
    void funcionarioNaoPodeCancelarAtividade()
            throws Exception {

        Activity activity = createActivity();

        services.getActivityService().assignEmployee(
                activity.getId(),
                employeeId,
                managerId
        );

        assertThrows(IllegalArgumentException.class, () ->
                services.getActivityService().updateStatusByEmployee(
                        activity.getId(),
                        employeeId,
                        Activity.Status.CANCELADA
                )
        );
    }
}
