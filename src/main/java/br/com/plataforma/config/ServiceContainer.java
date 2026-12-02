package br.com.plataforma.config;

import br.com.plataforma.employee.service.EmployeeService;

import br.com.plataforma.team.repository.TeamRepository;
import br.com.plataforma.team.service.TeamService;

import br.com.plataforma.work.repository.WorkRepository;
import br.com.plataforma.work.service.WorkService;

import br.com.plataforma.activity.repository.ActivityRepository;
import br.com.plataforma.activity.repository.ActivityUpdateRepository;
import br.com.plataforma.activity.service.ActivityService;

import br.com.plataforma.errorreport.repository.ErrorReportRepository;
import br.com.plataforma.errorreport.service.ErrorReportService;
import br.com.plataforma.login.repository.UserRepository;

public class ServiceContainer {

    private final EmployeeService employeeService;

    private final TeamService teamService;
    private final WorkService workService;
    private final ActivityService activityService;
    private final ErrorReportService errorReportService;

    public ServiceContainer(EmployeeService employeeService) {

        this.employeeService = employeeService;

        TeamRepository teamRepository = new TeamRepository();
        WorkRepository workRepository = new WorkRepository();
        ActivityRepository activityRepository = new ActivityRepository();
        ActivityUpdateRepository activityUpdateRepository =
                new ActivityUpdateRepository();

        teamService = new TeamService(
                teamRepository,
                employeeService
        );

        workService = new WorkService(
                workRepository,
                activityRepository,
                teamService,
                employeeService
        );

        activityService = new ActivityService(
                activityRepository,
                activityUpdateRepository,
                workService,
                teamService,
                employeeService
        );

        errorReportService = new ErrorReportService(
                new ErrorReportRepository(),
                new UserRepository()
        );
    }

    public EmployeeService getEmployeeService() {
        return employeeService;
    }

    public TeamService getTeamService() {
        return teamService;
    }

    public WorkService getWorkService() {
        return workService;
    }

    public ActivityService getActivityService() {
        return activityService;
    }

    public ErrorReportService getErrorReportService() {
        return errorReportService;
    }
}
