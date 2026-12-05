
package br.com.plataforma.workspace.controller;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.controller.LoginController;
import br.com.plataforma.login.model.User;
import br.com.plataforma.session.Session;

import br.com.plataforma.workspace.manager.controller.ManagerWorkspaceController;
import br.com.plataforma.workspace.employee.controller.EmployeeWorkspaceController;
import br.com.plataforma.workspace.director.controller.DirectorWorkspaceController;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;

import javafx.scene.Parent;
import javafx.scene.Scene;

import javafx.scene.control.Button;
import javafx.scene.control.Label;

import javafx.scene.layout.BorderPane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

public class WorkspaceController {

    @FXML
    private BorderPane workspaceRoot;

    @FXML
    private VBox navigationContainer;

    @FXML
    private VBox contentContainer;

    @FXML
    private Label userNameLabel;

    @FXML
    private Label roleLabel;

    @FXML
    private Label sessionLabel;

    private User currentUser;
    private Role currentRole;

    private Instant sessionStart;
    private Timeline sessionTimeline;

    private ServiceContainer serviceContainer;

    private ManagerWorkspaceController managerWorkspaceController;
    private DirectorWorkspaceController directorWorkspaceController;
    private EmployeeWorkspaceController employeeWorkspaceController;

    private String currentPage;

    // =========================================================
    // INJEÇÃO DE DEPENDÊNCIAS
    // =========================================================

    public void setServiceContainer(
            ServiceContainer serviceContainer
    ) {

        if (serviceContainer == null) {
            throw new IllegalArgumentException(
                    "ServiceContainer não pode ser nulo."
            );
        }

        this.serviceContainer = serviceContainer;
    }

    // =========================================================
    // USUÁRIO E SESSÃO
    // =========================================================

    public void setUser(User user) {

        User sessionUser = Session.getCurrentUser();

        if (sessionUser == null
                || user == null
                || sessionUser.getId() != user.getId()
                || sessionUser.getEmployee() == null
                || sessionUser.getRole() == null) {

            throw new IllegalStateException(
                    "Não existe uma sessão válida para este usuário."
            );
        }

        currentUser = sessionUser;
        currentRole = sessionUser.getRole();

        userNameLabel.setText(
                currentUser.getEmployee().getName()
        );

        roleLabel.setText(
                getRoleName(currentRole)
        );

        buildNavigation();

        switch (currentRole) {

            case GESTOR ->
                    loadManagerWorkspace();

            case FUNCIONARIO ->
                    loadEmployeeWorkspace();

            case DIRETOR ->
                    loadDirectorWorkspace();
        }

        startSessionTimer();
    }

    private String getRoleName(Role role) {

        return switch (role) {
            case FUNCIONARIO -> "Funcionário";
            case GESTOR -> "Gestor";
            case DIRETOR -> "Diretor";
        };
    }

    // =========================================================
    // NAVEGAÇÃO
    // =========================================================

    private List<String> getAllowedPages() {

        return switch (currentRole) {

            case FUNCIONARIO -> List.of(
                    "Dashboard",
                    "Meus trabalhos",
                    "Requisições",
                    "Meu grupo"
            );

            case GESTOR -> List.of(
                    "Funcionários",
                    "Equipes",
                    "Trabalhos"
            );

            case DIRETOR -> List.of(
                    "Dashboard",
                    "Trabalhos",
                    "Relatórios",
                    "Avaliações",
                    "Reuniões"
            );
        };
    }

    private void buildNavigation() {

        navigationContainer.setVisible(true);
        navigationContainer.setManaged(true);

        navigationContainer.getChildren().clear();

        for (String page : getAllowedPages()) {

            Button button = new Button(page);

            button.getStyleClass().add(
                    "navigation-button"
            );

            button.setMaxWidth(
                    Double.MAX_VALUE
            );

            button.setOnAction(
                    event -> navigateTo(page)
            );

            navigationContainer.getChildren().add(
                    button
            );
        }
    }

    private void navigateTo(String page) {

        if (!getAllowedPages().contains(page)) {
            return;
        }

        currentPage = page;

        updateNavigationSelection();

        switch (currentRole) {

            // -------------------------------------------------
            // GESTOR
            // -------------------------------------------------

            case GESTOR -> {

                if (managerWorkspaceController == null) {
                    return;
                }

                switch (page) {

                    case "Funcionários" ->
                            managerWorkspaceController.showEmployees();

                    case "Equipes" ->
                            managerWorkspaceController.showTeams();

                    case "Trabalhos" ->
                            managerWorkspaceController.showWorks();

                    default -> {
                        return;
                    }
                }
            }

            // -------------------------------------------------
            // FUNCIONÁRIO
            // -------------------------------------------------

            case FUNCIONARIO -> {

                if (employeeWorkspaceController == null) {
                    return;
                }

                employeeWorkspaceController.showPage(page);
            }

            // -------------------------------------------------
            // DIRETOR
            // -------------------------------------------------

            case DIRETOR -> {

                if (directorWorkspaceController == null) {
                    return;
                }

                switch (page) {

                    case "Dashboard" ->
                            directorWorkspaceController.showDashboard();

                    case "Trabalhos" ->
                            directorWorkspaceController.showWorks();

                    case "Relatórios" ->
                            directorWorkspaceController.showReports();

                    case "Avaliações" ->
                            directorWorkspaceController.showEvaluations();

                    case "Reuniões" ->
                            directorWorkspaceController.showMeetings();

                    default -> {
                        return;
                    }
                }
            }
        }
    }

    private void updateNavigationSelection() {

        for (var node : navigationContainer.getChildren()) {

            if (!(node instanceof Button button)) {
                continue;
            }

            button.getStyleClass().remove(
                    "navigation-button-active"
            );

            if (button.getText().equals(currentPage)) {

                button.getStyleClass().add(
                        "navigation-button-active"
                );
            }
        }
    }

    // =========================================================
    // WORKSPACE DO GESTOR
    // =========================================================

    private void loadManagerWorkspace() {

        contentContainer.getChildren().clear();

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/workspace/manager/manager-workspace.fxml"
                    )
            );

            Parent managerRoot = loader.load();

            managerWorkspaceController =
                    loader.getController();

            managerWorkspaceController.setServiceContainer(
                    serviceContainer
            );

            managerWorkspaceController.setUser(
                    currentUser
            );

            contentContainer.getChildren().add(
                    managerRoot
            );

            VBox.setVgrow(
                    managerRoot,
                    Priority.ALWAYS
            );

            currentPage = null;

            updateNavigationSelection();

        } catch (IOException e) {

            e.printStackTrace();

            managerWorkspaceController = null;

            showErrorPage(
                    "Não foi possível carregar o workspace do gestor."
            );
        }
    }

    // =========================================================
    // WORKSPACE DO FUNCIONÁRIO
    // =========================================================

    private void loadEmployeeWorkspace() {

        contentContainer.getChildren().clear();

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/workspace/employee/employee-workspace.fxml"
                    )
            );

            Parent employeeRoot = loader.load();

            employeeWorkspaceController =
                    loader.getController();

            employeeWorkspaceController.setServiceContainer(
                    serviceContainer
            );

            employeeWorkspaceController.setUser(
                    currentUser
            );

            contentContainer.getChildren().add(
                    employeeRoot
            );

            VBox.setVgrow(
                    employeeRoot,
                    Priority.ALWAYS
            );

            currentPage = "Dashboard";

            updateNavigationSelection();

        } catch (Exception e) {

            e.printStackTrace();

            employeeWorkspaceController = null;

            showErrorPage(
                    "Não foi possível carregar o workspace do funcionário."
            );
        }
    }

    // =========================================================
    // WORKSPACE DO DIRETOR
    // =========================================================

    private void loadDirectorWorkspace() {

        contentContainer.getChildren().clear();

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource(
                            "/fxml/workspace/director/director-workspace.fxml"
                    )
            );

            Parent directorRoot = loader.load();

            directorWorkspaceController =
                    loader.getController();

            directorWorkspaceController.setServiceContainer(
                    serviceContainer
            );

            directorWorkspaceController.setUser(
                    currentUser
            );

            contentContainer.getChildren().add(
                    directorRoot
            );

            VBox.setVgrow(
                    directorRoot,
                    Priority.ALWAYS
            );

            currentPage = "Dashboard";

            updateNavigationSelection();

        } catch (Exception e) {

            e.printStackTrace();

            directorWorkspaceController = null;

            showErrorPage(
                    "Não foi possível carregar o workspace do diretor."
            );
        }
    }

    // =========================================================
    // PÁGINAS GENÉRICAS
    // =========================================================

    private void showPage(String page) {

        if (currentRole == null
                || !getAllowedPages().contains(page)) {
            return;
        }

        currentPage = page;

        updateNavigationSelection();

        contentContainer.getChildren().clear();

        if ("Dashboard".equals(page)) {

            buildDashboard();

            return;
        }

        Label title = new Label(page);

        title.getStyleClass().add(
                "page-title"
        );

        Label description = new Label(
                "A área de " + page.toLowerCase()
                        + " será implementada nesta etapa do projeto."
        );

        description.getStyleClass().add(
                "page-subtitle"
        );

        description.setWrapText(true);

        VBox pageContent = new VBox(
                12,
                title,
                description
        );

        pageContent.getStyleClass().add(
                "page-section"
        );

        pageContent.setPadding(
                new javafx.geometry.Insets(25)
        );

        contentContainer.getChildren().add(
                pageContent
        );
    }

    // =========================================================
    // DASHBOARD GENÉRICO
    // =========================================================

    private void buildDashboard() {

        Label greeting = new Label(
                "Olá, "
                        + currentUser.getEmployee().getName()
                        + "!"
        );

        greeting.getStyleClass().add(
                "page-title"
        );

        Label subtitle = new Label(
                getDashboardDescription()
        );

        subtitle.getStyleClass().add(
                "page-subtitle"
        );

        subtitle.setWrapText(true);

        VBox dashboard = new VBox(
                10,
                greeting,
                subtitle
        );

        dashboard.getStyleClass().add(
                "dashboard-container"
        );

        dashboard.setPadding(
                new javafx.geometry.Insets(25)
        );

        contentContainer.getChildren().add(
                dashboard
        );
    }

    private String getDashboardDescription() {

        return switch (currentRole) {

            case FUNCIONARIO ->
                    "Acompanhe seus trabalhos, requisições "
                            + "e atividades.";

            case GESTOR ->
                    "Gerencie funcionários, equipes e trabalhos.";

            case DIRETOR ->
                    "Bem-vindo à Plataforma Corporativa.";
        };
    }

    // =========================================================
    // TELA DE ERRO
    // =========================================================

    private void showErrorPage(String message) {

        contentContainer.getChildren().clear();

        Label title = new Label(
                "Erro ao carregar a área de trabalho"
        );

        title.getStyleClass().add(
                "page-title"
        );

        Label description = new Label(message);

        description.getStyleClass().add(
                "page-subtitle"
        );

        description.setWrapText(true);

        VBox errorContent = new VBox(
                12,
                title,
                description
        );

        errorContent.setPadding(
                new javafx.geometry.Insets(25)
        );

        contentContainer.getChildren().add(
                errorContent
        );
    }

    // =========================================================
    // TIMER DA SESSÃO
    // =========================================================

    private void startSessionTimer() {

        if (sessionTimeline != null) {
            sessionTimeline.stop();
        }

        sessionStart = Instant.now();

        updateSessionTime();

        sessionTimeline = new Timeline(
                new KeyFrame(
                        Duration.seconds(1),
                        event -> updateSessionTime()
                )
        );

        sessionTimeline.setCycleCount(
                Timeline.INDEFINITE
        );

        sessionTimeline.play();
    }

    private void updateSessionTime() {

        if (sessionStart == null) {
            return;
        }

        long elapsed =
                Instant.now().getEpochSecond()
                        - sessionStart.getEpochSecond();

        long hours = elapsed / 3600;

        long minutes = (elapsed % 3600) / 60;

        long seconds = elapsed % 60;

        sessionLabel.setText(
                String.format(
                        "Sessão: %02d:%02d:%02d",
                        hours,
                        minutes,
                        seconds
                )
        );
    }

    // =========================================================
    // LOGOUT
    // =========================================================

    @FXML
    private void handleLogout() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource(
                        "/fxml/login/login.fxml"
                )
        );

        Parent loginRoot = loader.load();

        LoginController loginController =
                loader.getController();

        loginController.setServiceContainer(
                serviceContainer
        );

        if (sessionTimeline != null) {
            sessionTimeline.stop();
        }

        Session.end();

        currentUser = null;
        currentRole = null;
        currentPage = null;

        managerWorkspaceController = null;
        employeeWorkspaceController = null;
        directorWorkspaceController = null;

        sessionStart = null;

        Stage stage = (Stage) workspaceRoot
                .getScene()
                .getWindow();

        stage.setScene(
                new Scene(loginRoot)
        );

        stage.setTitle(
                "Plataforma Corporativa - Login"
        );

        stage.centerOnScreen();

        stage.setMaximized(false);
    }
}
