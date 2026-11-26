package br.com.plataforma.workspace.manager.controller;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.login.model.User;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import javafx.fxml.FXML;

import javafx.geometry.Insets;
import javafx.geometry.Pos;

import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ListCell;
import javafx.scene.control.ListView;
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


import java.util.HashSet;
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

        showPage(
                "Trabalhos",
                "Crie trabalhos, cadastre atividades e acompanhe seu andamento."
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

}