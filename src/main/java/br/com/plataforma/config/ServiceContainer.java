package br.com.plataforma.config;

import br.com.plataforma.employee.service.EmployeeService;

import br.com.plataforma.team.repository.TeamRepository;
import br.com.plataforma.team.service.TeamService;

import br.com.plataforma.work.repository.WorkRepository;
import br.com.plataforma.work.service.WorkService;

import br.com.plataforma.activity.repository.ActivityRepository;
import br.com.plataforma.activity.service.ActivityService;

public class ServiceContainer {

    private final EmployeeService employeeService;

    private final TeamService teamService;
    private final WorkService workService;
    private final ActivityService activityService;

    public ServiceContainer(EmployeeService employeeService) {

        this.employeeService = employeeService;

        TeamRepository teamRepository = new TeamRepository();
        WorkRepository workRepository = new WorkRepository();
        ActivityRepository activityRepository = new ActivityRepository();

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
                workService,
                teamService,
                employeeService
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
}
