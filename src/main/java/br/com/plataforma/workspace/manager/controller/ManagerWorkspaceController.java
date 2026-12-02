package br.com.plataforma.workspace.manager.controller;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.model.ActivityAssignment;
import br.com.plataforma.activity.ui.ActivityHistoryDialog;
import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.login.model.User;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;
import br.com.plataforma.work.model.Work;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import javafx.fxml.FXML;

import javafx.beans.property.ReadOnlyStringWrapper;

import javafx.geometry.Insets;
import javafx.geometry.Pos;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DateCell;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;

import javafx.scene.control.cell.PropertyValueFactory;

import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;


import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.List;
import java.util.Locale;
import java.util.Set;

public class ManagerWorkspaceController {

    @FXML
    private BorderPane pageContainer;

    private ServiceContainer serviceContainer;
    private User user;

    // =========================================================
    // INITIALIZATION
    // =========================================================

    public void setServiceContainer(
            ServiceContainer serviceContainer
    ) {
        this.serviceContainer = serviceContainer;
    }

    public void setUser(User user) {
        this.user = user;
        showWelcome();
    }

    @FXML
    public void initialize() {
    }

    // =========================================================
    // NAVIGATION
    // =========================================================

    public void showWelcome() {

        String name = "Gestor";

        if (user != null && user.getEmployee() != null) {
            name = user.getEmployee().getName();
        }

        showPage(
                "Olá, " + name,
                "Selecione uma opção na navegação para começar."
        );
    }

    // =========================================================
    // EMPLOYEES
    // =========================================================

    public void showEmployees() {

        if (!validateServices()) {
            return;
        }

        Label title = createTitle("Funcionários");

        Label subtitle = createSubtitle(
                "Consulte os funcionários cadastrados na empresa."
        );

        TextField searchField = new TextField();

        searchField.setPromptText(
                "Buscar por nome, e-mail ou ID..."
        );

        searchField.getStyleClass().add("search-field");

        Button refreshButton = new Button("Atualizar");

        refreshButton.getStyleClass().add("secondary-button");

        HBox searchBar = new HBox(
                10,
                searchField,
                refreshButton
        );

        searchBar.setAlignment(Pos.CENTER_LEFT);

        HBox.setHgrow(
                searchField,
                Priority.ALWAYS
        );

        TableView<Employee> employeeTable = new TableView<>();

        employeeTable.getStyleClass().add("employee-table");

        employeeTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        employeeTable.setPlaceholder(
                new Label("Nenhum funcionário encontrado.")
        );

        TableColumn<Employee, Integer> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(
                new PropertyValueFactory<>("id")
        );

        idColumn.setMinWidth(70);
        idColumn.setMaxWidth(100);

        TableColumn<Employee, String> nameColumn =
                new TableColumn<>("Nome");

        nameColumn.setCellValueFactory(
                new PropertyValueFactory<>("name")
        );

        nameColumn.setMinWidth(180);

        TableColumn<Employee, String> emailColumn =
                new TableColumn<>("E-mail");

        emailColumn.setCellValueFactory(
                new PropertyValueFactory<>("email")
        );

        emailColumn.setMinWidth(200);

        employeeTable.getColumns().addAll(
                idColumn,
                nameColumn,
                emailColumn
        );

        ObservableList<Employee> employees =
                FXCollections.observableArrayList();

        FilteredList<Employee> filteredEmployees =
                new FilteredList<>(employees);

        employeeTable.setItems(filteredEmployees);

        Label resultLabel = createSubtitle("");

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    String search = normalize(newValue);

                    filteredEmployees.setPredicate(employee -> {

                        if (search.isEmpty()) {
                            return true;
                        }

                        String name = normalize(
                                employee.getName()
                        );

                        String email = normalize(
                                employee.getEmail()
                        );

                        String id = String.valueOf(
                                employee.getId()
                        );

                        return name.contains(search)
                                || email.contains(search)
                                || id.contains(search);
                    });

                    updateResultLabel(
                            resultLabel,
                            filteredEmployees.size()
                    );
                }
        );

        Runnable loadEmployees = () -> {

            try {

                List<Employee> allEmployees =
                        serviceContainer
                                .getEmployeeService()
                                .findAllEmployees();

                employees.setAll(allEmployees);

                updateResultLabel(
                        resultLabel,
                        filteredEmployees.size()
                );

            } catch (Exception e) {

                showError(
                        "Erro ao carregar funcionários",
                        e.getMessage()
                );
            }
        };

        refreshButton.setOnAction(
                event -> loadEmployees.run()
        );

        VBox page = new VBox(
                18,
                title,
                subtitle,
                searchBar,
                resultLabel,
                employeeTable
        );

        page.getStyleClass().add("page-container");

        VBox.setVgrow(
                employeeTable,
                Priority.ALWAYS
        );

        pageContainer.setCenter(page);

        loadEmployees.run();
    }

    // =========================================================
    // TEAMS
    // =========================================================

    public void showTeams() {

        if (!validateServices()) {
            return;
        }

        Label title = createTitle("Equipes");

        Label subtitle = createSubtitle(
                "Organize os funcionários em equipes sob sua responsabilidade."
        );

        // -----------------------------------------------------
        // TEAM LIST
        // -----------------------------------------------------

        Label teamsTitle = new Label("Minhas equipes");

        teamsTitle.getStyleClass().add("section-title");

        ListView<Team> teamsList = new ListView<>();

        teamsList.getStyleClass().add("team-list");

        teamsList.setPlaceholder(
                new Label("Você ainda não possui equipes.")
        );

        teamsList.setCellFactory(list -> new ListCell<>() {

            @Override
            protected void updateItem(
                    Team team,
                    boolean empty
            ) {
                super.updateItem(team, empty);

                if (empty || team == null) {
                    setText(null);
                } else {
                    setText(team.getName());
                }
            }
        });

        Button createTeamButton = new Button("+ Criar equipe");
        stylePrimaryPageButton(createTeamButton);

        Button refreshTeamsButton = new Button("Atualizar");

        refreshTeamsButton.getStyleClass().add("secondary-button");

        VBox teamsPanel = new VBox(
                12,
                teamsTitle,
                teamsList,
                createTeamButton,
                refreshTeamsButton
        );

        teamsPanel.getStyleClass().add("teams-panel");

        teamsPanel.setMinWidth(220);
        teamsPanel.setPrefWidth(260);

        VBox.setVgrow(
                teamsList,
                Priority.ALWAYS
        );

        // -----------------------------------------------------
        // TEAM DETAILS
        // -----------------------------------------------------

        Label detailsTitle = createTitle(
                "Selecione uma equipe"
        );

        Label detailsDescription = createSubtitle(
                "Os detalhes e integrantes serão exibidos aqui."
        );

        Label membersTitle = new Label("Integrantes");

        membersTitle.getStyleClass().add("section-title");

        TableView<Employee> membersTable =
                new TableView<>();

        membersTable.getStyleClass().add("employee-table");

        membersTable.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        membersTable.setPlaceholder(
                new Label("Nenhum integrante nesta equipe.")
        );

        TableColumn<Employee, Integer> memberIdColumn =
                new TableColumn<>("ID");

        memberIdColumn.setCellValueFactory(
                new PropertyValueFactory<>("id")
        );

        memberIdColumn.setMaxWidth(90);

        TableColumn<Employee, String> memberNameColumn =
                new TableColumn<>("Nome");

        memberNameColumn.setCellValueFactory(
                new PropertyValueFactory<>("name")
        );

        TableColumn<Employee, String> memberEmailColumn =
                new TableColumn<>("E-mail");

        memberEmailColumn.setCellValueFactory(
                new PropertyValueFactory<>("email")
        );

        membersTable.getColumns().addAll(
                memberIdColumn,
                memberNameColumn,
                memberEmailColumn
        );

        Button addMemberButton = new Button(
                "Adicionar funcionário"
        );
        stylePrimaryPageButton(addMemberButton);

        Button removeMemberButton = new Button(
                "Remover selecionado"
        );

        removeMemberButton.getStyleClass().add("secondary-button");

        Button refreshMembersButton = new Button(
                "Atualizar integrantes"
        );

        refreshMembersButton.getStyleClass().add("secondary-button");

        HBox memberActions = new HBox(
                10,
                addMemberButton,
                removeMemberButton,
                refreshMembersButton
        );

        memberActions.setAlignment(Pos.CENTER_LEFT);

        VBox detailsPanel = new VBox(
                15,
                detailsTitle,
                detailsDescription,
                membersTitle,
                membersTable,
                memberActions
        );

        detailsPanel.getStyleClass().add("team-details");

        VBox.setVgrow(
                membersTable,
                Priority.ALWAYS
        );

        HBox mainContent = new HBox(
                20,
                teamsPanel,
                detailsPanel
        );

        mainContent.getStyleClass().add("teams-layout");

        HBox.setHgrow(
                detailsPanel,
                Priority.ALWAYS
        );

        // -----------------------------------------------------
        // SELECTED TEAM
        // -----------------------------------------------------

        final Team[] selectedTeam = {null};

        Runnable clearTeamDetails = () -> {

            selectedTeam[0] = null;

            detailsTitle.setText(
                    "Selecione uma equipe"
            );

            detailsDescription.setText(
                    "Os detalhes e integrantes serão exibidos aqui."
            );

            membersTable.getItems().clear();

            addMemberButton.setDisable(true);
            removeMemberButton.setDisable(true);
            refreshMembersButton.setDisable(true);
        };

        Runnable loadMembers = () -> {

            Team team = selectedTeam[0];

            if (team == null) {
                return;
            }

            try {

                List<TeamMember> teamMembers =
                        serviceContainer
                                .getTeamService()
                                .findTeamMembers(team.getId());

                ObservableList<Employee> employees =
                        FXCollections.observableArrayList();

                for (TeamMember member : teamMembers) {

                    Employee employee =
                            serviceContainer
                                    .getEmployeeService()
                                    .findEmployeeById(
                                            member.getEmployeeId()
                                    );

                    employees.add(employee);
                }

                membersTable.setItems(employees);

            } catch (Exception e) {

                showError(
                        "Erro ao carregar integrantes",
                        e.getMessage()
                );
            }
        };

        teamsList.getSelectionModel()
                .selectedItemProperty()
                .addListener(
                        (observable, oldTeam, newTeam) -> {

                            if (newTeam == null) {

                                clearTeamDetails.run();

                                return;
                            }

                            selectedTeam[0] = newTeam;

                            detailsTitle.setText(
                                    newTeam.getName()
                            );

                            String description =
                                    newTeam.getDescription();

                            if (description == null
                                    || description.isBlank()) {

                                description =
                                        "Esta equipe não possui descrição.";
                            }

                            detailsDescription.setText(
                                    description
                            );

                            addMemberButton.setDisable(false);
                            removeMemberButton.setDisable(false);
                            refreshMembersButton.setDisable(false);

                            loadMembers.run();
                        }
                );

        // -----------------------------------------------------
        // LOAD TEAMS
        // -----------------------------------------------------

        Runnable loadTeams = () -> {

            try {

                List<Team> managerTeams =
                        serviceContainer
                                .getTeamService()
                                .findTeamsByManager(
                                        user.getEmployee().getId()
                                );

                teamsList.getItems().setAll(
                        managerTeams
                );

                if (!managerTeams.isEmpty()) {

                    teamsList.getSelectionModel()
                            .selectFirst();

                } else {

                    clearTeamDetails.run();
                }

            } catch (Exception e) {

                showError(
                        "Erro ao carregar equipes",
                        e.getMessage()
                );
            }
        };

        refreshTeamsButton.setOnAction(
                event -> loadTeams.run()
        );

        refreshMembersButton.setOnAction(
                event -> loadMembers.run()
        );

        // -----------------------------------------------------
        // CREATE TEAM
        // -----------------------------------------------------

        createTeamButton.setOnAction(event -> {

            String[] teamData = showCreateTeamDialog();

            if (teamData == null) {
                return;
            }

            try {

                Team createdTeam = serviceContainer
                        .getTeamService()
                        .createTeam(
                                teamData[0],
                                teamData[1],
                                user.getEmployee().getId()
                        );

                loadTeams.run();

                for (int i = 0; i < teamsList.getItems().size(); i++) {

                    Team team = teamsList.getItems().get(i);

                    if (team.getId() == createdTeam.getId()) {
                        teamsList.getSelectionModel().select(i);
                        break;
                    }
                }

                showInfo(
                        "Equipe criada",
                        "A equipe \"" + createdTeam.getName()
                                + "\" foi criada com sucesso."
                );

            } catch (Exception e) {

                showError(
                        "Erro ao criar equipe",
                        e.getMessage()
                );
            }
        });

        // -----------------------------------------------------
        // ADD MEMBER
        // -----------------------------------------------------

        addMemberButton.setOnAction(event -> {

            Team team = selectedTeam[0];

            if (team == null) {
                return;
            }

            try {

                List<Employee> allEmployees = serviceContainer
                        .getEmployeeService()
                        .findAllEmployees();

                List<TeamMember> currentMembers = serviceContainer
                        .getTeamService()
                        .findTeamMembers(team.getId());

                Set<Integer> existingIds = new HashSet<>();

                for (TeamMember member : currentMembers) {
                    existingIds.add(member.getEmployeeId());
                }

                List<Employee> availableEmployees = allEmployees.stream()
                        .filter(employee -> !existingIds.contains(employee.getId()))
                        .toList();

                if (availableEmployees.isEmpty()) {
                    showInfo(
                            "Sem funcionários disponíveis",
                            "Todos os funcionários já fazem parte desta equipe."
                    );
                    return;
                }

                Employee selectedEmployee = showEmployeeSelectionDialog(
                        team,
                        availableEmployees
                );

                if (selectedEmployee == null) {
                    return;
                }

                serviceContainer
                        .getTeamService()
                        .addEmployeeToTeam(team.getId(), selectedEmployee.getId());

                loadMembers.run();

                showInfo(
                        "Funcionário adicionado",
                        selectedEmployee.getName()
                                + " foi adicionado à equipe "
                                + team.getName()
                                + "."
                );

            } catch (Exception e) {

                showError(
                        "Erro ao adicionar funcionário",
                        e.getMessage()
                );
            }
        });

        // -----------------------------------------------------
        // REMOVE MEMBER
        // -----------------------------------------------------

        removeMemberButton.setOnAction(event -> {

            Team team = selectedTeam[0];

            Employee employee =
                    membersTable.getSelectionModel()
                            .getSelectedItem();

            if (team == null || employee == null) {

                showInfo(
                        "Selecione um integrante",
                        "Selecione um funcionário na tabela para removê-lo."
                );

                return;
            }

            boolean confirmed = showConfirmation(
                    "Remover integrante",
                    "Remover " + employee.getName()
                            + " da equipe " + team.getName() + "?",
                    "O funcionário deixará de fazer parte desta equipe."
            );

            if (confirmed) {

                try {

                    serviceContainer
                            .getTeamService()
                            .removeEmployeeFromTeam(
                                    team.getId(),
                                    employee.getId()
                            );

                    loadMembers.run();

                    showInfo(
                            "Integrante removido",
                            employee.getName()
                                    + " foi removido da equipe "
                                    + team.getName() + "."
                    );

                } catch (Exception e) {

                    showError(
                            "Erro ao remover integrante",
                            e.getMessage()
                    );
                }
            }
        });

        // -----------------------------------------------------
        // PAGE
        // -----------------------------------------------------

        VBox page = new VBox(
                18,
                title,
                subtitle,
                mainContent
        );

        page.getStyleClass().add("page-container");

        VBox.setVgrow(
                mainContent,
                Priority.ALWAYS
        );

        pageContainer.setCenter(page);

        loadTeams.run();
    }

    // =========================================================
    // WORKS
    // =========================================================

    public void showWorks() {

        if (!validateServices()) {
            return;
        }

        Label title = createTitle("Trabalhos");
        Label subtitle = createSubtitle(
                "Gerencie os trabalhos vinculados às equipes sob sua responsabilidade."
        );

        TextField searchField = new TextField();
        searchField.setPromptText("Buscar por trabalho, equipe ou ID...");
        searchField.getStyleClass().add("search-field");
        HBox.setHgrow(searchField, Priority.ALWAYS);

        Label resultLabel = createSubtitle("0 trabalhos encontrados");

        Button createWorkButton = new Button("+ Criar trabalho");
        stylePrimaryPageButton(createWorkButton);

        Button refreshButton = new Button("Atualizar");
        refreshButton.getStyleClass().add("secondary-button");

        HBox toolbar = new HBox(
                12,
                searchField,
                resultLabel,
                createWorkButton,
                refreshButton
        );
        toolbar.setAlignment(Pos.CENTER_LEFT);

        TableView<Work> workTable = new TableView<>();
        workTable.getStyleClass().add("employee-table");
        workTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        workTable.setPlaceholder(new Label("Nenhum trabalho encontrado."));
        // Mantém espaço suficiente para visualizar vários trabalhos de uma vez.
        // O conteúdo da página poderá rolar caso a janela não tenha altura suficiente.
        workTable.setPrefHeight(220);
        workTable.setMinHeight(190);

        Map<Integer, String> teamNames = new HashMap<>();
        Map<Integer, Double> progressByWorkId = new HashMap<>();

        TableColumn<Work, String> idColumn = new TableColumn<>("ID");
        idColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper("#" + cell.getValue().getId())
        );
        idColumn.setMinWidth(65);
        idColumn.setMaxWidth(85);

        TableColumn<Work, String> titleColumn = new TableColumn<>("Trabalho");
        titleColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getTitle())
        );
        titleColumn.setMinWidth(180);

        TableColumn<Work, String> teamColumn = new TableColumn<>("Equipe");
        teamColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        teamNames.getOrDefault(
                                cell.getValue().getTeamId(),
                                "Equipe #" + cell.getValue().getTeamId()
                        )
                )
        );
        teamColumn.setMinWidth(140);

        TableColumn<Work, String> deadlineColumn = new TableColumn<>("Prazo");
        deadlineColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatDate(cell.getValue().getDeadline()))
        );
        deadlineColumn.setMinWidth(105);

        TableColumn<Work, String> statusColumn = new TableColumn<>("Status");
        statusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatWorkStatus(cell.getValue().getStatus()))
        );
        statusColumn.setMinWidth(125);

        TableColumn<Work, String> progressColumn = new TableColumn<>("Progresso");
        progressColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        String.format(
                                Locale.forLanguageTag("pt-BR"),
                                "%.0f%%",
                                progressByWorkId.getOrDefault(cell.getValue().getId(), 0.0)
                        )
                )
        );
        progressColumn.setMinWidth(100);

        workTable.getColumns().addAll(
                idColumn,
                titleColumn,
                teamColumn,
                deadlineColumn,
                statusColumn,
                progressColumn
        );

        ObservableList<Work> works = FXCollections.observableArrayList();
        FilteredList<Work> filteredWorks = new FilteredList<>(works, work -> true);
        workTable.setItems(filteredWorks);

        ObservableList<Team> managedTeams = FXCollections.observableArrayList();

        Label detailsTitle = createTitle("Selecione um trabalho");
        Label detailsDescription = createSubtitle(
                "As informações do trabalho selecionado serão exibidas aqui."
        );
        detailsDescription.setWrapText(true);
        Label teamDetail = createSubtitle("Equipe: -");
        Label startDateDetail = createSubtitle("Início: -");
        Label deadlineDetail = createSubtitle("Prazo: -");

        Label statusDetail = new Label("Status: -");
        statusDetail.setStyle(
                "-fx-text-fill: #67E8F9;"
                        + "-fx-font-size: 12px;"
                        + "-fx-font-weight: bold;"
        );

        Label progressTitle = new Label("Progresso geral");
        progressTitle.getStyleClass().add("section-title");
        ProgressBar progressBar = new ProgressBar(0);
        progressBar.setMaxWidth(Double.MAX_VALUE);
        progressBar.setPrefWidth(320);
        Label progressValue = createSubtitle("0% concluído");

        HBox progressRow = new HBox(12, progressBar, progressValue);
        progressRow.setAlignment(Pos.CENTER_LEFT);
        HBox.setHgrow(progressBar, Priority.ALWAYS);

        VBox detailsPanel = new VBox(
                10,
                detailsTitle,
                detailsDescription,
                teamDetail,
                startDateDetail,
                deadlineDetail,
                statusDetail,
                progressTitle,
                progressRow
        );
        detailsPanel.getStyleClass().add("team-details");

        // -----------------------------------------------------
        // ACTIVITIES OF THE SELECTED WORK
        // -----------------------------------------------------

        Label activitiesTitle = new Label("Atividades do trabalho");
        activitiesTitle.getStyleClass().add("section-title");

        Label activitiesSubtitle = createSubtitle(
                "Selecione um trabalho para consultar e gerenciar suas atividades."
        );
        activitiesSubtitle.setWrapText(true);

        TableView<Activity> activityTable = new TableView<>();
        activityTable.getStyleClass().add("employee-table");
        activityTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        activityTable.setPrefHeight(205);
        activityTable.setMinHeight(170);
        activityTable.setPlaceholder(
                new Label("Este trabalho ainda não possui atividades.")
        );

        TableColumn<Activity, String> activityIdColumn = new TableColumn<>("ID");
        activityIdColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper("#" + cell.getValue().getId())
        );
        activityIdColumn.setMinWidth(55);
        activityIdColumn.setMaxWidth(75);

        TableColumn<Activity, String> activityTitleColumn = new TableColumn<>("Atividade");
        activityTitleColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getTitle())
        );
        activityTitleColumn.setMinWidth(180);

        TableColumn<Activity, String> activityDeadlineColumn = new TableColumn<>("Prazo");
        activityDeadlineColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatDate(cell.getValue().getDeadline()))
        );
        activityDeadlineColumn.setMinWidth(105);

        TableColumn<Activity, String> activityStatusColumn = new TableColumn<>("Status");
        activityStatusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(formatActivityStatus(cell.getValue().getStatus()))
        );
        activityStatusColumn.setMinWidth(115);

        activityTable.getColumns().addAll(
                activityIdColumn,
                activityTitleColumn,
                activityDeadlineColumn,
                activityStatusColumn
        );

        ObservableList<Activity> activities = FXCollections.observableArrayList();
        activityTable.setItems(activities);

        Label activityDetails = createSubtitle(
                "Selecione uma atividade para visualizar sua descrição."
        );
        activityDetails.setWrapText(true);

        Button createActivityButton = new Button("+ Nova atividade");
        stylePrimaryPageButton(createActivityButton);

        Button editActivityButton = new Button("Editar atividade");
        editActivityButton.getStyleClass().add("secondary-button");
        editActivityButton.setDisable(true);

        Button cancelActivityButton = new Button("Cancelar atividade");
        cancelActivityButton.getStyleClass().add("secondary-button");
        cancelActivityButton.setDisable(true);

        Button activityHistoryButton = new Button("Histórico e atualizações");
        activityHistoryButton.getStyleClass().add("secondary-button");
        activityHistoryButton.setDisable(true);

        HBox activityActions = new HBox(
                10,
                createActivityButton,
                editActivityButton,
                cancelActivityButton
        );
        activityActions.setAlignment(Pos.CENTER_LEFT);

        HBox activityHistoryActions = new HBox(activityHistoryButton);
        activityHistoryActions.setAlignment(Pos.CENTER_LEFT);

        VBox activitiesPanel = new VBox(
                12,
                activitiesTitle,
                activitiesSubtitle,
                activityTable,
                activityDetails,
                activityActions,
                activityHistoryActions
        );
        activitiesPanel.getStyleClass().add("activity-section");

        // -----------------------------------------------------
        // EMPLOYEE ASSIGNMENTS FOR SELECTED ACTIVITY
        // -----------------------------------------------------

        Label assignmentsTitle = new Label("Funcionários responsáveis");
        assignmentsTitle.getStyleClass().add("section-title");
        Label assignmentsSubtitle = createSubtitle(
                "Selecione uma atividade para consultar seus responsáveis."
        );
        assignmentsSubtitle.setWrapText(true);

        TableView<Employee> assignmentTable = new TableView<>();
        assignmentTable.getStyleClass().add("employee-table");
        assignmentTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        assignmentTable.setPrefHeight(150);
        assignmentTable.setMinHeight(110);
        assignmentTable.setPlaceholder(
                new Label("Nenhum funcionário atribuído a esta atividade.")
        );

        TableColumn<Employee, String> assignedIdColumn = new TableColumn<>("ID");
        assignedIdColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper("#" + cell.getValue().getId())
        );
        assignedIdColumn.setMinWidth(60);
        assignedIdColumn.setMaxWidth(85);

        TableColumn<Employee, String> assignedNameColumn = new TableColumn<>("Funcionário");
        assignedNameColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getName())
        );
        assignedNameColumn.setMinWidth(170);

        TableColumn<Employee, String> assignedEmailColumn = new TableColumn<>("E-mail");
        assignedEmailColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(cell.getValue().getEmail())
        );
        assignedEmailColumn.setMinWidth(190);

        assignmentTable.getColumns().addAll(
                assignedIdColumn, assignedNameColumn, assignedEmailColumn
        );
        ObservableList<Employee> assignedEmployees = FXCollections.observableArrayList();
        assignmentTable.setItems(assignedEmployees);

        Button assignEmployeeButton = new Button("+ Atribuir funcionário");
        stylePrimaryPageButton(assignEmployeeButton);
        assignEmployeeButton.setDisable(true);

        Button removeAssignmentButton = new Button("Remover atribuição");
        removeAssignmentButton.getStyleClass().add("secondary-button");
        removeAssignmentButton.setDisable(true);

        HBox assignmentActions = new HBox(10, assignEmployeeButton, removeAssignmentButton);
        assignmentActions.setAlignment(Pos.CENTER_LEFT);

        VBox assignmentsPanel = new VBox(
                10,
                assignmentsTitle,
                assignmentsSubtitle,
                assignmentTable,
                assignmentActions
        );
        assignmentsPanel.getStyleClass().add("activity-section");

        // -----------------------------------------------------
        // THREE-COLUMN WORK MANAGEMENT LAYOUT
        // Trabalho | Atividades | Funcionários responsáveis
        // -----------------------------------------------------

        HBox managementColumns = new HBox(
                16,
                detailsPanel,
                activitiesPanel,
                assignmentsPanel
        );
        managementColumns.setAlignment(Pos.TOP_LEFT);
        managementColumns.setFillHeight(true);

        // Os três painéis dividem igualmente a largura disponível.
        for (VBox panel : List.of(
                detailsPanel,
                activitiesPanel,
                assignmentsPanel
        )) {
            panel.setMinWidth(0);
            panel.setPrefWidth(0);
            panel.setMaxWidth(Double.MAX_VALUE);
            HBox.setHgrow(panel, Priority.ALWAYS);
        }

        // As tabelas ocupam o espaço vertical disponível dentro dos painéis.
        VBox.setVgrow(activityTable, Priority.ALWAYS);
        VBox.setVgrow(assignmentTable, Priority.ALWAYS);

        // Reduz as larguras mínimas para acomodar as tabelas em colunas.
        activityIdColumn.setMinWidth(48);
        activityIdColumn.setMaxWidth(62);
        activityTitleColumn.setMinWidth(115);
        activityDeadlineColumn.setMinWidth(88);
        activityStatusColumn.setMinWidth(92);

        assignedIdColumn.setMinWidth(48);
        assignedIdColumn.setMaxWidth(62);
        assignedNameColumn.setMinWidth(105);
        assignedEmailColumn.setMinWidth(135);

        final Work[] selectedWork = {null};

        Runnable clearActivityDetails = () -> {
            activityDetails.setText(
                    "Selecione uma atividade para visualizar sua descrição."
            );
            editActivityButton.setDisable(true);
            cancelActivityButton.setDisable(true);
            activityHistoryButton.setDisable(true);
            assignEmployeeButton.setDisable(true);
            removeAssignmentButton.setDisable(true);
            assignedEmployees.clear();
            assignmentsSubtitle.setText(
                    "Selecione uma atividade para consultar seus responsáveis."
            );
        };

        Runnable loadActivities = () -> {
            Work work = selectedWork[0];
            activities.clear();
            activityTable.getSelectionModel().clearSelection();

            if (work == null) {
                activitiesSubtitle.setText(
                        "Selecione um trabalho para consultar e gerenciar suas atividades."
                );
                clearActivityDetails.run();
                return;
            }

            try {
                List<Activity> workActivities = serviceContainer
                        .getActivityService()
                        .findActivitiesByWork(work.getId());

                activities.setAll(workActivities);
                activitiesSubtitle.setText(
                        workActivities.size() == 1
                                ? "1 atividade cadastrada neste trabalho."
                                : workActivities.size() + " atividades cadastradas neste trabalho."
                );
                clearActivityDetails.run();

            } catch (Exception e) {
                showError("Erro ao carregar atividades", e.getMessage());
            }
        };

        Runnable loadAssignments = () -> {
            Activity activity = activityTable.getSelectionModel().getSelectedItem();
            assignedEmployees.clear();
            assignmentTable.getSelectionModel().clearSelection();
            if (activity == null || selectedWork[0] == null) {
                assignEmployeeButton.setDisable(true);
                removeAssignmentButton.setDisable(true);
                assignmentsSubtitle.setText(
                        "Selecione uma atividade para consultar seus responsáveis."
                );
                return;
            }

            try {
                List<ActivityAssignment> assignments = serviceContainer
                        .getActivityService()
                        .findAssignments(activity.getId(), user.getEmployee().getId());

                for (ActivityAssignment assignment : assignments) {
                    Employee employee = serviceContainer
                            .getEmployeeService()
                            .findEmployeeById(assignment.getEmployeeId());
                    assignedEmployees.add(employee);
                }

                assignmentsSubtitle.setText(assignedEmployees.size() == 1
                        ? "1 funcionário atribuído a esta atividade."
                        : assignedEmployees.size() + " funcionários atribuídos a esta atividade.");
                assignEmployeeButton.setDisable(
                        activity.getStatus() == Activity.Status.CANCELADA
                                || activity.getStatus() == Activity.Status.CONCLUIDA
                );
            } catch (Exception e) {
                showError("Erro ao carregar atribuições", e.getMessage());
            }
        };

        assignmentTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldEmployee, selectedEmployee) -> {
                    Activity selectedActivity =
                            activityTable.getSelectionModel().getSelectedItem();

                    boolean completedActivity = selectedActivity != null
                            && selectedActivity.getStatus() == Activity.Status.CONCLUIDA;
                    boolean completedWork = selectedWork[0] != null
                            && selectedWork[0].getStatus() == Work.Status.CONCLUIDO;

                    removeAssignmentButton.setDisable(
                            selectedEmployee == null || completedActivity || completedWork
                    );
                });

        activityTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldActivity, selectedActivity) -> {
                    if (selectedActivity == null) {
                        clearActivityDetails.run();
                        return;
                    }

                    String description = selectedActivity.getDescription();
                    activityDetails.setText(
                            (description == null || description.isBlank())
                                    ? "Esta atividade não possui descrição."
                                    : description
                    );

                    editActivityButton.setDisable(
                            selectedActivity.getStatus() == Activity.Status.CONCLUIDA
                                    || (selectedWork[0] != null
                                    && selectedWork[0].getStatus() == Work.Status.CONCLUIDO)
                    );
                    cancelActivityButton.setDisable(
                            selectedActivity.getStatus() == Activity.Status.CONCLUIDA
                                    || selectedActivity.getStatus() == Activity.Status.CANCELADA
                    );
                    activityHistoryButton.setDisable(false);
                    loadAssignments.run();
                });

        Runnable clearWorkDetails = () -> {
            selectedWork[0] = null;
            detailsTitle.setText("Selecione um trabalho");
            detailsDescription.setText(
                    "As informações do trabalho selecionado serão exibidas aqui."
            );
            teamDetail.setText("Equipe: -");
            startDateDetail.setText("Início: -");
            deadlineDetail.setText("Prazo: -");
            statusDetail.setText("Status: -");
            progressBar.setProgress(0);
            progressValue.setText("0% concluído");
            createActivityButton.setDisable(true);
            activities.clear();
            activityTable.getSelectionModel().clearSelection();
            loadActivities.run();
        };

        workTable.getSelectionModel()
                .selectedItemProperty()
                .addListener((observable, oldWork, selected) -> {
                    if (selected == null) {
                        clearWorkDetails.run();
                        return;
                    }

                    selectedWork[0] = selected;
                    createActivityButton.setDisable(
                            selected.getStatus() == Work.Status.CONCLUIDO
                    );

                    detailsTitle.setText(selected.getTitle());
                    String description = selected.getDescription();
                    detailsDescription.setText(
                            description == null || description.isBlank()
                                    ? "Este trabalho não possui descrição."
                                    : description
                    );
                    teamDetail.setText(
                            "Equipe: " + teamNames.getOrDefault(
                                    selected.getTeamId(),
                                    "Equipe #" + selected.getTeamId()
                            )
                    );
                    startDateDetail.setText("Início: " + formatDate(selected.getStartDate()));
                    deadlineDetail.setText("Prazo: " + formatDate(selected.getDeadline()));
                    statusDetail.setText(
                            "Status: " + formatWorkStatus(selected.getStatus())
                    );

                    double progress = progressByWorkId.getOrDefault(
                            selected.getId(),
                            0.0
                    );
                    progressBar.setProgress(progress / 100.0);
                    progressValue.setText(
                            String.format(
                                    Locale.forLanguageTag("pt-BR"),
                                    "%.0f%% concluído",
                                    progress
                            )
                    );

                    loadActivities.run();
                });

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> {
                    String search = normalize(newValue);
                    filteredWorks.setPredicate(work -> {
                        if (search.isEmpty()) {
                            return true;
                        }

                        String workTitle = normalize(work.getTitle());
                        String description = normalize(work.getDescription());
                        String teamName = normalize(
                                teamNames.getOrDefault(work.getTeamId(), "")
                        );
                        String id = String.valueOf(work.getId());

                        return workTitle.contains(search)
                                || description.contains(search)
                                || teamName.contains(search)
                                || id.contains(search);
                    });

                    updateWorkCount(resultLabel, filteredWorks.size());
                    if (filteredWorks.isEmpty()) {
                        workTable.getSelectionModel().clearSelection();
                    } else if (workTable.getSelectionModel().getSelectedItem() == null
                            || !filteredWorks.contains(
                                    workTable.getSelectionModel().getSelectedItem()
                            )) {
                        workTable.getSelectionModel().selectFirst();
                    }
                }
        );

        Runnable loadWorks = () -> {
            try {
                Work currentSelection = workTable.getSelectionModel().getSelectedItem();
                int selectedWorkId = currentSelection == null ? -1 : currentSelection.getId();

                List<Team> teams = serviceContainer
                        .getTeamService()
                        .findTeamsByManager(user.getEmployee().getId());
                managedTeams.setAll(teams);

                teamNames.clear();
                for (Team team : teams) {
                    teamNames.put(team.getId(), team.getName());
                }

                List<Work> managerWorks = serviceContainer
                        .getWorkService()
                        .findWorksByManager(user.getEmployee().getId());

                progressByWorkId.clear();
                for (Work work : managerWorks) {
                    progressByWorkId.put(
                            work.getId(),
                            serviceContainer
                                    .getWorkService()
                                    .calculateProgress(work.getId())
                    );
                }

                works.setAll(managerWorks);
                updateWorkCount(resultLabel, filteredWorks.size());
                createWorkButton.setDisable(managedTeams.isEmpty());

                if (filteredWorks.isEmpty()) {
                    workTable.getSelectionModel().clearSelection();
                } else {
                    int selectionIndex = -1;
                    for (int i = 0; i < filteredWorks.size(); i++) {
                        if (filteredWorks.get(i).getId() == selectedWorkId) {
                            selectionIndex = i;
                            break;
                        }
                    }

                    if (selectionIndex >= 0) {
                        workTable.getSelectionModel().select(selectionIndex);
                    } else {
                        workTable.getSelectionModel().selectFirst();
                    }
                }

            } catch (Exception e) {
                showError("Erro ao carregar trabalhos", e.getMessage());
            }
        };

        createWorkButton.setOnAction(event -> {
            if (managedTeams.isEmpty()) {
                showInfo(
                        "Nenhuma equipe cadastrada",
                        "Crie uma equipe antes de cadastrar um trabalho."
                );
                return;
            }

            WorkFormData formData = showCreateWorkDialog(List.copyOf(managedTeams));
            if (formData == null) {
                return;
            }

            try {
                Work createdWork = serviceContainer
                        .getWorkService()
                        .createWork(
                                formData.title(),
                                formData.description(),
                                formData.teamId(),
                                user.getEmployee().getId(),
                                formData.startDate(),
                                formData.deadline()
                        );

                searchField.clear();
                loadWorks.run();

                for (int i = 0; i < filteredWorks.size(); i++) {
                    if (filteredWorks.get(i).getId() == createdWork.getId()) {
                        workTable.getSelectionModel().select(i);
                        break;
                    }
                }

                showInfo(
                        "Trabalho criado",
                        "O trabalho \"" + createdWork.getTitle()
                                + "\" foi criado com sucesso."
                );

            } catch (Exception e) {
                showError("Erro ao criar trabalho", e.getMessage());
            }
        });

        assignEmployeeButton.setOnAction(event -> {
            Work work = selectedWork[0];
            Activity activity = activityTable.getSelectionModel().getSelectedItem();
            if (work == null || activity == null) {
                return;
            }
            if (activity.getStatus() == Activity.Status.CANCELADA) {
                showInfo("Atividade cancelada", "Não é possível atribuir funcionários a uma atividade cancelada.");
                return;
            }

            if (activity.getStatus() == Activity.Status.CONCLUIDA) {
                showInfo(
                        "Atividade concluída",
                        "Não é possível alterar as atribuições de uma atividade concluída."
                );
                return;
            }

            try {
                List<TeamMember> members = serviceContainer
                        .getTeamService()
                        .findTeamMembers(work.getTeamId());
                Set<Integer> alreadyAssigned = new HashSet<>();
                for (Employee employee : assignedEmployees) {
                    alreadyAssigned.add(employee.getId());
                }

                List<Employee> eligibleEmployees = new java.util.ArrayList<>();
                for (TeamMember member : members) {
                    if (alreadyAssigned.contains(member.getEmployeeId())) {
                        continue;
                    }
                    eligibleEmployees.add(serviceContainer
                            .getEmployeeService()
                            .findEmployeeById(member.getEmployeeId()));
                }

                if (eligibleEmployees.isEmpty()) {
                    showInfo(
                            "Nenhum funcionário disponível",
                            "Todos os integrantes da equipe já estão atribuídos a esta atividade."
                    );
                    return;
                }

                Team team = serviceContainer.getTeamService().findTeamById(work.getTeamId());
                Employee selectedEmployee = showEmployeeSelectionDialog(team, eligibleEmployees);
                if (selectedEmployee == null) {
                    return;
                }

                serviceContainer.getActivityService().assignEmployee(
                        activity.getId(),
                        selectedEmployee.getId(),
                        user.getEmployee().getId()
                );
                loadAssignments.run();
                showInfo(
                        "Funcionário atribuído",
                        selectedEmployee.getName() + " foi atribuído à atividade \""
                                + activity.getTitle() + "\"."
                );
            } catch (Exception e) {
                showError("Erro ao atribuir funcionário", e.getMessage());
            }
        });

        removeAssignmentButton.setOnAction(event -> {
            Activity activity = activityTable.getSelectionModel().getSelectedItem();
            Employee selectedEmployee = assignmentTable.getSelectionModel().getSelectedItem();
            if (activity == null || selectedEmployee == null) {
                return;
            }

            if (!showConfirmation(
                    "Remover atribuição",
                    "Remover " + selectedEmployee.getName() + " desta atividade?",
                    "O funcionário deixará de ter esta atividade atribuída."
            )) {
                return;
            }

            try {
                serviceContainer.getActivityService().removeAssignment(
                        activity.getId(),
                        selectedEmployee.getId(),
                        user.getEmployee().getId()
                );
                loadAssignments.run();
                showInfo("Atribuição removida", "O funcionário foi removido da atividade.");
            } catch (Exception e) {
                showError("Erro ao remover atribuição", e.getMessage());
            }
        });

        activityHistoryButton.setOnAction(event -> {
            Activity selectedActivity =
                    activityTable.getSelectionModel().getSelectedItem();

            if (selectedActivity == null || user == null) {
                return;
            }

            ActivityHistoryDialog.show(
                    pageContainer.getScene().getWindow(),
                    selectedActivity,
                    user,
                    serviceContainer
            );
        });

        createActivityButton.setOnAction(event -> {
            Work work = selectedWork[0];
            if (work == null) {
                return;
            }

            if (work.getStatus() == Work.Status.CONCLUIDO) {
                showInfo(
                        "Trabalho concluído",
                        "Não é possível adicionar atividades a um trabalho concluído."
                );
                return;
            }

            ActivityFormData formData = showActivityFormDialog(work, null);
            if (formData == null) {
                return;
            }

            try {
                Activity createdActivity = serviceContainer
                        .getActivityService()
                        .createActivity(
                                work.getId(),
                                formData.title(),
                                formData.description(),
                                formData.deadline(),
                                user.getEmployee().getId()
                        );

                loadWorks.run();
                selectActivityById(activityTable, createdActivity.getId());

                showInfo(
                        "Atividade criada",
                        "A atividade \"" + createdActivity.getTitle()
                                + "\" foi adicionada ao trabalho \""
                                + work.getTitle() + "\"."
                );

            } catch (Exception e) {
                showError("Erro ao criar atividade", e.getMessage());
            }
        });

        editActivityButton.setOnAction(event -> {
            Work work = selectedWork[0];
            Activity selectedActivity = activityTable.getSelectionModel().getSelectedItem();
            if (work == null || selectedActivity == null) {
                return;
            }

            if (selectedActivity.getStatus() == Activity.Status.CONCLUIDA) {
                showInfo(
                        "Atividade concluída",
                        "Atividades concluídas não podem ser editadas."
                );
                return;
            }

            ActivityFormData formData = showActivityFormDialog(work, selectedActivity);
            if (formData == null) {
                return;
            }

            try {
                Activity updatedActivity = new Activity(
                        selectedActivity.getId(),
                        selectedActivity.getWorkId(),
                        formData.title(),
                        formData.description(),
                        selectedActivity.getStatus(),
                        formData.deadline(),
                        selectedActivity.getCreatedAt(),
                        selectedActivity.getUpdatedAt()
                );

                serviceContainer
                        .getActivityService()
                        .updateActivity(updatedActivity, user.getEmployee().getId());

                loadActivities.run();
                selectActivityById(activityTable, selectedActivity.getId());

                showInfo(
                        "Atividade atualizada",
                        "As informações da atividade foram atualizadas."
                );

            } catch (Exception e) {
                showError("Erro ao atualizar atividade", e.getMessage());
            }
        });

        cancelActivityButton.setOnAction(event -> {
            Work work = selectedWork[0];
            Activity selectedActivity = activityTable.getSelectionModel().getSelectedItem();
            if (work == null || selectedActivity == null) {
                return;
            }

            boolean confirmed = showConfirmation(
                    "Cancelar atividade",
                    "Cancelar \"" + selectedActivity.getTitle() + "\"?",
                    "A atividade permanecerá registrada, mas deixará de contar como atividade ativa no progresso do trabalho."
            );
            if (!confirmed) {
                return;
            }

            try {
                serviceContainer
                        .getActivityService()
                        .updateStatusByManager(
                                selectedActivity.getId(),
                                user.getEmployee().getId(),
                                Activity.Status.CANCELADA
                        );

                loadWorks.run();
                selectActivityById(activityTable, selectedActivity.getId());

                showInfo(
                        "Atividade cancelada",
                        "A atividade foi cancelada com sucesso."
                );

            } catch (Exception e) {
                showError("Erro ao cancelar atividade", e.getMessage());
            }
        });

        refreshButton.setOnAction(event -> loadWorks.run());

        VBox page = new VBox(
                16,
                title,
                subtitle,
                toolbar,
                workTable,
                managementColumns
        );
        page.getStyleClass().add("page-container");
        VBox.setVgrow(workTable, Priority.NEVER);
        VBox.setVgrow(managementColumns, Priority.ALWAYS);

        pageContainer.setCenter(page);
        loadWorks.run();
    }

    private ActivityFormData showActivityFormDialog(
            Work work,
            Activity existingActivity
    ) {
        boolean editing = existingActivity != null;
        String windowTitle = editing ? "Editar atividade" : "Nova atividade";

        Stage stage = createModalStage(windowTitle);
        VBox root = createModalRoot(530, 560);

        Label title = createModalTitle(windowTitle);
        Label description = createModalDescription(
                "Trabalho: " + work.getTitle()
        );

        Label activityTitleLabel = new Label("Título da atividade");
        styleModalLabel(activityTitleLabel);

        TextField titleField = new TextField();
        titleField.setPromptText("Ex.: Implementar tela de autenticação");
        styleModalTextField(titleField);
        if (editing) {
            titleField.setText(existingActivity.getTitle());
        }

        Label activityDescriptionLabel = new Label("Descrição");
        styleModalLabel(activityDescriptionLabel);

        TextArea descriptionField = new TextArea();
        descriptionField.setPromptText("Descreva o que precisa ser realizado (opcional)");
        descriptionField.setWrapText(true);
        descriptionField.setPrefRowCount(4);
        styleModalTextArea(descriptionField);
        if (editing && existingActivity.getDescription() != null) {
            descriptionField.setText(existingActivity.getDescription());
        }

        Label deadlineLabel = new Label("Prazo da atividade");
        styleModalLabel(deadlineLabel);

        DatePicker deadlinePicker = new DatePicker();
        deadlinePicker.setPromptText("Selecione o prazo (opcional)");
        styleModalDatePicker(deadlinePicker);

        // Impede escolher no calendário uma data posterior ao prazo do trabalho.
        LocalDate workDeadline = work.getDeadline();
        if (workDeadline != null) {
            deadlinePicker.setDayCellFactory(picker -> new DateCell() {
                @Override
                public void updateItem(LocalDate date, boolean empty) {
                    super.updateItem(date, empty);
                    setDisable(!empty && date != null && date.isAfter(workDeadline));
                }
            });
        }

        if (editing) {
            deadlinePicker.setValue(existingActivity.getDeadline());
        }

        Label validationLabel = createModalDescription("");
        validationLabel.setStyle(
                "-fx-text-fill: #FCA5A5;"
                        + "-fx-font-size: 12px;"
        );

        // Identifica registros antigos que tenham prazo incompatível,
        // permitindo que o gestor os corrija ao editar a atividade.
        if (editing
                && existingActivity.getDeadline() != null
                && workDeadline != null
                && existingActivity.getDeadline().isAfter(workDeadline)) {
            validationLabel.setText(
                    "O prazo atual ultrapassa o prazo final do trabalho. "
                            + "Escolha uma data até " + formatDate(workDeadline) + "."
            );
        }

        Button saveButton = createModalButton(
                editing ? "Salvar alterações" : "Criar atividade",
                true
        );
        Button cancelButton = createModalButton("Cancelar", false);

        ActivityFormData[] result = new ActivityFormData[1];

        saveButton.setOnAction(event -> {
            String activityTitle = titleField.getText() == null
                    ? ""
                    : titleField.getText().trim();

            if (activityTitle.isBlank()) {
                validationLabel.setText("Informe o título da atividade.");
                titleField.requestFocus();
                return;
            }

            if (activityTitle.length() > 150) {
                validationLabel.setText(
                        "O título deve ter no máximo 150 caracteres."
                );
                titleField.requestFocus();
                return;
            }

            LocalDate activityDeadline = deadlinePicker.getValue();
            if (activityDeadline != null
                    && workDeadline != null
                    && activityDeadline.isAfter(workDeadline)) {
                validationLabel.setText(
                        "O prazo da atividade não pode ultrapassar "
                                + formatDate(workDeadline) + "."
                );
                deadlinePicker.requestFocus();
                return;
            }

            result[0] = new ActivityFormData(
                    activityTitle,
                    descriptionField.getText(),
                    activityDeadline
            );
            stage.close();
        });

        cancelButton.setOnAction(event -> stage.close());

        VBox form = new VBox(
                9,
                activityTitleLabel,
                titleField,
                activityDescriptionLabel,
                descriptionField,
                deadlineLabel,
                deadlinePicker,
                validationLabel
        );
        VBox.setVgrow(descriptionField, Priority.ALWAYS);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        root.getChildren().addAll(
                title,
                description,
                form,
                spacer,
                createModalActions(saveButton, cancelButton)
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();
        return result[0];
    }

    private void selectActivityById(
            TableView<Activity> activityTable,
            int activityId
    ) {
        for (int i = 0; i < activityTable.getItems().size(); i++) {
            if (activityTable.getItems().get(i).getId() == activityId) {
                activityTable.getSelectionModel().select(i);
                activityTable.scrollTo(i);
                return;
            }
        }
    }

    private WorkFormData showCreateWorkDialog(List<Team> teams) {

        Stage stage = createModalStage("Criar trabalho");
        VBox root = createModalRoot(560, 650);

        Label title = createModalTitle("Criar trabalho");
        Label description = createModalDescription(
                "Defina os dados do trabalho e vincule-o a uma das suas equipes."
        );

        Label titleLabel = new Label("Título do trabalho");
        styleModalLabel(titleLabel);
        TextField titleField = new TextField();
        titleField.setPromptText("Ex.: Desenvolvimento do módulo financeiro");
        styleModalTextField(titleField);

        Label descriptionLabel = new Label("Descrição");
        styleModalLabel(descriptionLabel);
        TextArea descriptionField = new TextArea();
        descriptionField.setPromptText("Descreva o objetivo e o escopo do trabalho (opcional)");
        descriptionField.setWrapText(true);
        descriptionField.setPrefRowCount(3);
        descriptionField.setPrefHeight(90);
        styleModalTextArea(descriptionField);

        Label teamLabel = new Label("Equipe responsável");
        styleModalLabel(teamLabel);
        ComboBox<Team> teamCombo = new ComboBox<>(
                FXCollections.observableArrayList(teams)
        );
        teamCombo.setPromptText("Selecione uma equipe");
        teamCombo.setMaxWidth(Double.MAX_VALUE);
        teamCombo.setStyle(
                "-fx-background-color: #1E293B;"
                        + "-fx-border-color: #3B4D63;"
                        + "-fx-border-radius: 7px;"
                        + "-fx-background-radius: 7px;"
        );
        teamCombo.setCellFactory(list -> new ListCell<>() {
            @Override
            protected void updateItem(Team team, boolean empty) {
                super.updateItem(team, empty);
                setText(empty || team == null ? null : team.getName());
                setStyle(
                        "-fx-background-color: #1E293B;"
                                + "-fx-text-fill: #F8FAFC;"
                                + "-fx-padding: 9px 10px;"
                );
            }
        });
        teamCombo.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(Team team, boolean empty) {
                super.updateItem(team, empty);
                setText(empty || team == null ? null : team.getName());
                setStyle(
                        "-fx-background-color: #1E293B;"
                                + "-fx-text-fill: #F8FAFC;"
                                + "-fx-padding: 7px 8px;"
                );
            }
        });

        Label datesLabel = new Label("Período do trabalho");
        styleModalLabel(datesLabel);
        DatePicker startDatePicker = new DatePicker();
        startDatePicker.setPromptText("Data de início");
        styleModalDatePicker(startDatePicker);
        DatePicker deadlinePicker = new DatePicker();
        deadlinePicker.setPromptText("Prazo final");
        styleModalDatePicker(deadlinePicker);

        HBox datesRow = new HBox(10, startDatePicker, deadlinePicker);
        HBox.setHgrow(startDatePicker, Priority.ALWAYS);
        HBox.setHgrow(deadlinePicker, Priority.ALWAYS);

        Label validationLabel = createModalDescription("");
        validationLabel.setStyle(
                "-fx-text-fill: #FCA5A5;"
                        + "-fx-font-size: 12px;"
        );

        Button createButton = createModalButton("Criar trabalho", true);
        Button cancelButton = createModalButton("Cancelar", false);
        WorkFormData[] result = new WorkFormData[1];

        createButton.setOnAction(event -> {
            String workTitle = titleField.getText() == null
                    ? ""
                    : titleField.getText().trim();

            if (workTitle.isBlank()) {
                validationLabel.setText("Informe o título do trabalho.");
                titleField.requestFocus();
                return;
            }

            Team selectedTeam = teamCombo.getValue();
            if (selectedTeam == null) {
                validationLabel.setText("Selecione a equipe responsável.");
                teamCombo.requestFocus();
                return;
            }

            LocalDate startDate = startDatePicker.getValue();
            LocalDate deadline = deadlinePicker.getValue();
            if (startDate != null && deadline != null
                    && deadline.isBefore(startDate)) {
                validationLabel.setText(
                        "O prazo final não pode ser anterior à data de início."
                );
                deadlinePicker.requestFocus();
                return;
            }

            result[0] = new WorkFormData(
                    workTitle,
                    descriptionField.getText(),
                    selectedTeam.getId(),
                    startDate,
                    deadline
            );
            stage.close();
        });

        cancelButton.setOnAction(event -> stage.close());

        VBox form = new VBox(
                9,
                titleLabel,
                titleField,
                descriptionLabel,
                descriptionField,
                teamLabel,
                teamCombo,
                datesLabel,
                datesRow,
                validationLabel
        );
        VBox.setVgrow(descriptionField, Priority.ALWAYS);

        root.getChildren().addAll(
                title,
                description,
                form,
                new Region(),
                createModalActions(createButton, cancelButton)
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();
        return result[0];
    }

    private void styleModalDatePicker(DatePicker picker) {
        // A data deve ser escolhida pelo calendário, não digitada livremente.
        picker.setEditable(false);
        picker.getEditor().setEditable(false);

        // Mantém a apresentação das datas no padrão brasileiro.
        DateTimeFormatter brazilianDateFormat =
                DateTimeFormatter.ofPattern("dd/MM/uuuu")
                        .withResolverStyle(java.time.format.ResolverStyle.STRICT);

        picker.setConverter(new javafx.util.StringConverter<>() {
            @Override
            public String toString(LocalDate date) {
                return date == null ? "" : brazilianDateFormat.format(date);
            }

            @Override
            public LocalDate fromString(String text) {
                if (text == null || text.isBlank()) {
                    return null;
                }

                return LocalDate.parse(text.trim(), brazilianDateFormat);
            }
        });

        picker.setMaxWidth(Double.MAX_VALUE);
        picker.setStyle(
                "-fx-background-color: #1E293B;"
                        + "-fx-border-color: #3B4D63;"
                        + "-fx-border-radius: 7px;"
                        + "-fx-background-radius: 7px;"
        );
        picker.getEditor().setStyle(
                "-fx-background-color: #1E293B;"
                        + "-fx-text-fill: #F8FAFC;"
                        + "-fx-prompt-text-fill: #94A3B8;"
                        + "-fx-highlight-fill: #0E7490;"
                        + "-fx-highlight-text-fill: #FFFFFF;"
                        + "-fx-padding: 9px 8px;"
                        + "-fx-font-size: 12px;"
        );
    }

    private String formatDate(LocalDate date) {
        return date == null
                ? "Não definida"
                : date.format(DateTimeFormatter.ofPattern("dd/MM/yyyy"));
    }

    private String formatWorkStatus(Work.Status status) {
        if (status == null) {
            return "Não definido";
        }

        return switch (status) {
            case PLANEJADO -> "Planejado";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDO -> "Concluído";
            case CANCELADO -> "Cancelado";
        };
    }

    private String formatActivityStatus(Activity.Status status) {
        if (status == null) {
            return "Não definido";
        }

        return switch (status) {
            case PENDENTE -> "Pendente";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDA -> "Concluída";
            case CANCELADA -> "Cancelada";
        };
    }

    private void updateWorkCount(Label label, int count) {
        label.setText(
                count == 1
                        ? "1 trabalho encontrado"
                        : count + " trabalhos encontrados"
        );
    }

    // =========================================================
    // COMMON COMPONENTS
    // =========================================================

    private Label createTitle(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("page-title");

        return label;
    }

    private Label createSubtitle(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("page-subtitle");

        return label;
    }

    private String normalize(String text) {

        if (text == null) {
            return "";
        }

        return text.trim().toLowerCase(Locale.ROOT);
    }

    private void updateResultLabel(
            Label label,
            int count
    ) {

        label.setText(
                count == 1
                        ? "1 funcionário encontrado"
                        : count + " funcionários encontrados"
        );
    }

    // =========================================================
    // VALIDATION
    // =========================================================

    private boolean validateServices() {

        if (serviceContainer == null) {

            showError(
                    "Erro de inicialização",
                    "Os serviços da aplicação não foram configurados."
            );

            return false;
        }

        if (user == null || user.getEmployee() == null) {

            showError(
                    "Erro de sessão",
                    "Não foi possível identificar o gestor logado."
            );

            return false;
        }

        return true;
    }

    // =========================================================
    // GENERIC PAGE
    // =========================================================

    private void showPage(
            String title,
            String description
    ) {

        Label titleLabel = createTitle(title);

        Label descriptionLabel = createSubtitle(
                description
        );

        VBox page = new VBox(
                12,
                titleLabel,
                descriptionLabel
        );

        page.getStyleClass().add("page-container");

        pageContainer.setCenter(page);
    }

    // =========================================================
    // JANELAS MODAIS
    // =========================================================

    /**
     * Cria uma janela modal independente do DialogPane padrão do JavaFX.
     * Toda a aparência é aplicada diretamente aos controles, sem depender
     * do workspace.css ou de regras globais de CSS.
     */
    private Stage createModalStage(String title) {

        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setResizable(false);

        if (pageContainer != null
                && pageContainer.getScene() != null
                && pageContainer.getScene().getWindow() != null) {

            stage.initOwner(pageContainer.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);

        } else {
            stage.initModality(Modality.APPLICATION_MODAL);
        }

        return stage;
    }

    private VBox createModalRoot(double width, double height) {

        VBox root = new VBox(15);
        root.setAlignment(Pos.TOP_LEFT);
        root.setPadding(new Insets(24));
        root.setPrefSize(width, height);
        root.setStyle(
                "-fx-background-color: #0B1220;"
                        + "-fx-border-color: #263449;"
        );

        return root;
    }

    private Label createModalTitle(String text) {

        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle(
                "-fx-text-fill: #F8FAFC;"
                        + "-fx-font-size: 18px;"
                        + "-fx-font-weight: bold;"
        );
        return label;
    }

    private Label createModalDescription(String text) {

        Label label = new Label(text);
        label.setWrapText(true);
        label.setStyle(
                "-fx-text-fill: #AFC0D4;"
                        + "-fx-font-size: 12px;"
        );
        return label;
    }

    private void styleModalLabel(Label label) {
        label.setStyle(
                "-fx-text-fill: #E2E8F0;"
                        + "-fx-font-size: 13px;"
                        + "-fx-font-weight: bold;"
        );
    }

    private void styleModalTextField(TextField field) {
        field.setMaxWidth(Double.MAX_VALUE);
        field.setStyle(
                "-fx-background-color: #1E293B;"
                        + "-fx-text-fill: #F8FAFC;"
                        + "-fx-prompt-text-fill: #94A3B8;"
                        + "-fx-highlight-fill: #0E7490;"
                        + "-fx-highlight-text-fill: #FFFFFF;"
                        + "-fx-border-color: #3B4D63;"
                        + "-fx-border-width: 1px;"
                        + "-fx-border-radius: 7px;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 11px 12px;"
                        + "-fx-font-size: 13px;"
        );
    }

    private void styleModalTextArea(TextArea area) {
        area.setMaxWidth(Double.MAX_VALUE);
        area.setStyle(
                "-fx-control-inner-background: #1E293B;"
                        + "-fx-text-fill: #F8FAFC;"
                        + "-fx-prompt-text-fill: #94A3B8;"
                        + "-fx-highlight-fill: #0E7490;"
                        + "-fx-highlight-text-fill: #FFFFFF;"
                        + "-fx-border-color: #3B4D63;"
                        + "-fx-border-width: 1px;"
                        + "-fx-border-radius: 7px;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-font-size: 13px;"
        );
    }

    /**
     * Aplica o estilo diretamente aos botões de ação da página de equipes.
     * Não depende do workspace.css, evitando conflitos com o tema padrão do JavaFX.
     */
    private void stylePrimaryPageButton(Button button) {
        button.setMinWidth(160);
        button.setMinHeight(42);
        button.setPrefHeight(42);
        button.setMaxWidth(Double.MAX_VALUE);

        Runnable refreshStyle = () -> {
            String background;
            String border;
            String text;
            String cursor;

            if (button.isDisabled()) {
                background = "#263449";
                border = "#334155";
                text = "#94A3B8";
                cursor = "default";
            } else if (button.isPressed()) {
                background = "#0E7490";
                border = "#0E7490";
                text = "#FFFFFF";
                cursor = "hand";
            } else if (button.isHover()) {
                background = "#06B6D4";
                border = "#22D3EE";
                text = "#FFFFFF";
                cursor = "hand";
            } else {
                background = "#0891B2";
                border = "#0891B2";
                text = "#FFFFFF";
                cursor = "hand";
            }

            button.setStyle(
                    "-fx-background-color: " + background + ";"
                            + "-fx-text-fill: " + text + ";"
                            + "-fx-font-family: 'Segoe UI';"
                            + "-fx-font-size: 13px;"
                            + "-fx-font-weight: bold;"
                            + "-fx-padding: 10px 16px;"
                            + "-fx-background-radius: 8px;"
                            + "-fx-border-color: " + border + ";"
                            + "-fx-border-width: 1px;"
                            + "-fx-border-radius: 8px;"
                            + "-fx-cursor: " + cursor + ";"
                            + "-fx-opacity: 1;"
            );
        };

        button.hoverProperty().addListener(
                (observable, wasHover, isHover) -> refreshStyle.run()
        );
        button.pressedProperty().addListener(
                (observable, wasPressed, isPressed) -> refreshStyle.run()
        );
        button.disabledProperty().addListener(
                (observable, wasDisabled, isDisabled) -> refreshStyle.run()
        );

        refreshStyle.run();
    }

    private Button createModalButton(String text, boolean primary) {

        Button button = new Button(text);
        button.setMinWidth(105);
        button.setPrefHeight(38);
        button.setDefaultButton(primary);
        button.setCancelButton(!primary);

        String normalStyle = primary
                ? "-fx-background-color: #0891B2;"
                        + "-fx-text-fill: #FFFFFF;"
                        + "-fx-font-weight: bold;"
                : "-fx-background-color: #263449;"
                        + "-fx-text-fill: #E2E8F0;";

        String hoverStyle = primary
                ? "-fx-background-color: #06B6D4;"
                        + "-fx-text-fill: #FFFFFF;"
                        + "-fx-font-weight: bold;"
                : "-fx-background-color: #3A4B63;"
                        + "-fx-text-fill: #FFFFFF;";

        button.setStyle(
                normalStyle
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 18px;"
                        + "-fx-font-size: 13px;"
                        + "-fx-cursor: hand;"
        );

        button.setOnMouseEntered(event -> button.setStyle(
                hoverStyle
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 18px;"
                        + "-fx-font-size: 13px;"
                        + "-fx-cursor: hand;"
        ));

        button.setOnMouseExited(event -> button.setStyle(
                normalStyle
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 18px;"
                        + "-fx-font-size: 13px;"
                        + "-fx-cursor: hand;"
        ));

        return button;
    }

    private HBox createModalActions(Button primary, Button secondary) {

        HBox actions = new HBox(10, secondary, primary);
        actions.setAlignment(Pos.CENTER_RIGHT);
        return actions;
    }

    private String[] showCreateTeamDialog() {

        Stage stage = createModalStage("Criar equipe");
        VBox root = createModalRoot(500, 390);

        Label title = createModalTitle("Criar equipe");
        Label description = createModalDescription(
                "Informe um nome e, se desejar, uma descrição para a nova equipe."
        );

        Label nameLabel = new Label("Nome da equipe");
        styleModalLabel(nameLabel);

        TextField nameField = new TextField();
        nameField.setPromptText("Ex.: Equipe de Desenvolvimento");
        styleModalTextField(nameField);

        Label descriptionLabel = new Label("Descrição");
        styleModalLabel(descriptionLabel);

        TextArea descriptionField = new TextArea();
        descriptionField.setPromptText("Descreva brevemente o objetivo da equipe (opcional)");
        descriptionField.setWrapText(true);
        descriptionField.setPrefRowCount(4);
        descriptionField.setPrefHeight(105);
        styleModalTextArea(descriptionField);

        String[][] result = new String[1][];

        Button createButton = createModalButton("Criar equipe", true);
        Button cancelButton = createModalButton("Cancelar", false);

        createButton.setOnAction(event -> {

            String name = nameField.getText() == null
                    ? ""
                    : nameField.getText().trim();

            if (name.isBlank()) {
                nameField.setPromptText("O nome da equipe é obrigatório");
                nameField.requestFocus();
                return;
            }

            result[0] = new String[]{name, descriptionField.getText()};
            stage.close();
        });

        cancelButton.setOnAction(event -> stage.close());

        VBox form = new VBox(9,
                nameLabel,
                nameField,
                descriptionLabel,
                descriptionField
        );
        VBox.setVgrow(descriptionField, Priority.ALWAYS);

        root.getChildren().addAll(
                title,
                description,
                form,
                new javafx.scene.layout.Region(),
                createModalActions(createButton, cancelButton)
        );
        VBox.setVgrow(form, Priority.ALWAYS);

        stage.setScene(new Scene(root));
        stage.showAndWait();

        return result[0];
    }

    private Employee showEmployeeSelectionDialog(
            Team team,
            List<Employee> availableEmployees
    ) {

        Stage stage = createModalStage("Adicionar funcionário");
        VBox root = createModalRoot(540, 560);

        Label title = createModalTitle("Adicionar funcionário");
        Label description = createModalDescription(
                "Selecione quem fará parte da equipe " + team.getName() + "."
        );

        TextField searchField = new TextField();
        searchField.setPromptText("Pesquisar por nome ou ID...");
        styleModalTextField(searchField);

        ObservableList<Employee> employeeItems =
                FXCollections.observableArrayList(availableEmployees);

        FilteredList<Employee> filteredEmployees =
                new FilteredList<>(employeeItems, employee -> true);

        ListView<Employee> employeeList = new ListView<>(filteredEmployees);
        employeeList.setPrefHeight(390);
        employeeList.setStyle(
                "-fx-background-color: #0B1220;"
                        + "-fx-control-inner-background: #0B1220;"
                        + "-fx-border-color: #334155;"
                        + "-fx-border-width: 1px;"
                        + "-fx-border-radius: 8px;"
                        + "-fx-background-radius: 8px;"
        );

        employeeList.setCellFactory(list -> new ListCell<>() {

            {
                selectedProperty().addListener((observable, wasSelected, isSelected) ->
                        updateCellBackground());
                hoverProperty().addListener((observable, wasHover, isHover) ->
                        updateCellBackground());
            }

            private void updateCellBackground() {

                if (isEmpty()) {
                    setStyle("-fx-background-color: #0B1220; -fx-padding: 10px;");
                } else if (isSelected()) {
                    setStyle("-fx-background-color: #164E63; -fx-padding: 10px;");
                } else if (isHover()) {
                    setStyle("-fx-background-color: #1E293B; -fx-padding: 10px;");
                } else {
                    setStyle("-fx-background-color: #0B1220; -fx-padding: 10px;");
                }
            }

            @Override
            protected void updateItem(Employee employee, boolean empty) {
                super.updateItem(employee, empty);

                if (empty || employee == null) {
                    setText(null);
                    setGraphic(null);
                } else {
                    Label idLabel = new Label("#" + employee.getId());
                    idLabel.setStyle(
                            "-fx-background-color: #1E293B;"
                                    + "-fx-background-radius: 6px;"
                                    + "-fx-text-fill: #67E8F9;"
                                    + "-fx-font-size: 12px;"
                                    + "-fx-font-weight: bold;"
                                    + "-fx-padding: 7px 10px;"
                    );

                    Label nameLabel = new Label(employee.getName());
                    nameLabel.setStyle(
                            "-fx-text-fill: #F8FAFC;"
                                    + "-fx-font-size: 13px;"
                                    + "-fx-font-weight: bold;"
                    );

                    Label emailLabel = new Label(employee.getEmail());
                    emailLabel.setStyle(
                            "-fx-text-fill: #AFC0D4;"
                                    + "-fx-font-size: 11px;"
                    );

                    VBox employeeText = new VBox(4, nameLabel, emailLabel);
                    HBox row = new HBox(12, idLabel, employeeText);
                    row.setAlignment(Pos.CENTER_LEFT);
                    row.setStyle("-fx-background-color: transparent;");

                    setText(null);
                    setGraphic(row);
                }

                updateCellBackground();
            }
        });

        Label countLabel = createModalDescription(
                availableEmployees.size() + " funcionários disponíveis"
        );

        searchField.textProperty().addListener(
                (observable, oldValue, newValue) -> {

                    String search = normalize(newValue);

                    filteredEmployees.setPredicate(employee ->
                            search.isEmpty()
                                    || normalize(employee.getName()).contains(search)
                                    || String.valueOf(employee.getId()).contains(search)
                    );

                    countLabel.setText(
                            filteredEmployees.size() == 1
                                    ? "1 funcionário encontrado"
                                    : filteredEmployees.size() + " funcionários encontrados"
                    );

                    if (filteredEmployees.isEmpty()) {
                        employeeList.getSelectionModel().clearSelection();
                    } else {
                        employeeList.getSelectionModel().selectFirst();
                    }
                }
        );

        Label emptyListLabel = new Label(
                "Nenhum funcionário corresponde à pesquisa."
        );
        emptyListLabel.setStyle(
                "-fx-text-fill: #94A3B8;"
                        + "-fx-font-size: 12px;"
        );
        employeeList.setPlaceholder(emptyListLabel);

        Button addButton = createModalButton("Adicionar", true);
        Button cancelButton = createModalButton("Cancelar", false);
        Employee[] result = new Employee[1];

        addButton.disableProperty().bind(
                employeeList.getSelectionModel().selectedItemProperty().isNull()
        );

        addButton.setOnAction(event -> {
            result[0] = employeeList.getSelectionModel().getSelectedItem();
            stage.close();
        });

        cancelButton.setOnAction(event -> stage.close());

        employeeList.setOnMouseClicked(event -> {
            if (event.getClickCount() == 2
                    && employeeList.getSelectionModel().getSelectedItem() != null) {
                addButton.fire();
            }
        });

        HBox actions = createModalActions(addButton, cancelButton);
        VBox.setVgrow(employeeList, Priority.ALWAYS);

        root.getChildren().addAll(
                title,
                description,
                searchField,
                countLabel,
                employeeList,
                actions
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();

        return result[0];
    }

    private void showError(String title, String message) {
        showMessage(
                title,
                message == null || message.isBlank()
                        ? "Ocorreu um erro inesperado."
                        : message
        );
    }

    private void showInfo(String title, String message) {
        showMessage(title, message);
    }

    private void showMessage(String title, String message) {

        Stage stage = createModalStage(title);
        VBox root = createModalRoot(440, 230);

        Label heading = createModalTitle(title);
        Label body = createModalDescription(message);
        body.setStyle(
                "-fx-text-fill: #E2E8F0;"
                        + "-fx-font-size: 13px;"
        );

        Button closeButton = createModalButton("Entendi", true);
        closeButton.setOnAction(event -> stage.close());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        HBox actions = new HBox(closeButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(
                heading,
                body,
                spacer,
                actions
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();
    }

    private boolean showConfirmation(
            String title,
            String header,
            String message
    ) {

        Stage stage = createModalStage(title);
        VBox root = createModalRoot(460, 250);

        Label heading = createModalTitle(header);
        Label body = createModalDescription(message);
        body.setStyle("-fx-text-fill: #E2E8F0; -fx-font-size: 13px;");

        boolean[] confirmed = {false};

        Button confirmButton = createModalButton("Confirmar", true);
        Button cancelButton = createModalButton("Cancelar", false);

        confirmButton.setOnAction(event -> {
            confirmed[0] = true;
            stage.close();
        });
        cancelButton.setOnAction(event -> stage.close());

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        root.getChildren().addAll(
                heading,
                body,
                spacer,
                createModalActions(confirmButton, cancelButton)
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();

        return confirmed[0];
    }


    private record WorkFormData(
            String title,
            String description,
            int teamId,
            LocalDate startDate,
            LocalDate deadline
    ) {
    }

    private record ActivityFormData(
            String title,
            String description,
            LocalDate deadline
    ) {
    }

}