
package br.com.plataforma.workspace.controller;

import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;
import br.com.plataforma.session.Session;

import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import javafx.util.Duration;

import java.io.IOException;
import java.time.Instant;
import java.util.List;

public class WorkspaceController {

    @FXML private BorderPane workspaceRoot;
    @FXML private VBox navigationContainer;
    @FXML private VBox contentContainer;

    @FXML private Label userNameLabel;
    @FXML private Label roleLabel;
    @FXML private Label sessionLabel;

    private User currentUser;
    private Role currentRole;

    private Instant sessionStart;
    private Timeline sessionTimeline;

    public void setUser(User user) {

        User sessionUser = Session.getCurrentUser();

        if (sessionUser == null || user == null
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

        roleLabel.setText(getRoleName(currentRole));

        buildNavigation();
        showPage("Dashboard");
        startSessionTimer();
    }

    private String getRoleName(Role role) {

        return switch (role) {
            case FUNCIONARIO -> "Funcionário";
            case GESTOR -> "Gestor";
            case DIRETOR -> "Diretor";
        };
    }

    private List<String> getAllowedPages() {

        return switch (currentRole) {

            case FUNCIONARIO -> List.of(
                    "Dashboard",
                    "Meus trabalhos",
                    "Requisições",
                    "Meu grupo"
            );

            case GESTOR -> List.of(
                    "Dashboard",
                    "Meus trabalhos",
                    "Requisições",
                    "Meu grupo",
                    "Funcionários",
                    "Gestão de trabalhos",
                    "Equipe"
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

        navigationContainer.getChildren().clear();

        for (String page : getAllowedPages()) {

            Button button = new Button(page);

            button.getStyleClass().add("navigation-button");
            button.setMaxWidth(Double.MAX_VALUE);

            button.setOnAction(event -> showPage(page));

            navigationContainer.getChildren().add(button);
        }
    }

    private void showPage(String page) {

        if (currentRole == null
                || !getAllowedPages().contains(page)) {
            return;
        }

        contentContainer.getChildren().clear();

        if ("Dashboard".equals(page)) {
            buildDashboard();
            return;
        }

        Label title = new Label(page);
        title.getStyleClass().add("page-title");

        Label description = new Label(
                "A área de " + page.toLowerCase()
                        + " será implementada nesta etapa do projeto."
        );

        description.getStyleClass().add("page-subtitle");
        description.setWrapText(true);

        VBox pageContent = new VBox(12, title, description);
        pageContent.getStyleClass().add("page-section");

        contentContainer.getChildren().add(pageContent);
    }

    private void buildDashboard() {

        Label greeting = new Label(
                "Olá, " + currentUser.getEmployee().getName() + "!"
        );

        greeting.getStyleClass().add("page-title");

        Label subtitle = new Label(
                getDashboardDescription()
        );

        subtitle.getStyleClass().add("page-subtitle");

        VBox heading = new VBox(6, greeting, subtitle);

        HBox metrics = new HBox(15);
        metrics.getStyleClass().add("metrics-container");

        switch (currentRole) {

            case FUNCIONARIO -> metrics.getChildren().addAll(
                    createMetricCard(
                            "TRABALHOS ATIVOS",
                            "03",
                            "Atividades em andamento"
                    ),
                    createMetricCard(
                            "CONCLUÍDOS",
                            "12",
                            "Trabalhos finalizados"
                    ),
                    createMetricCard(
                            "REQUISIÇÕES",
                            "02",
                            "Aguardando resposta"
                    )
            );

            case GESTOR -> metrics.getChildren().addAll(
                    createMetricCard(
                            "FUNCIONÁRIOS",
                            "08",
                            "Sob sua responsabilidade"
                    ),
                    createMetricCard(
                            "TRABALHOS ATIVOS",
                            "14",
                            "Em andamento na equipe"
                    ),
                    createMetricCard(
                            "PENDÊNCIAS",
                            "05",
                            "Precisam de acompanhamento"
                    )
            );

            case DIRETOR -> metrics.getChildren().addAll(
                    createMetricCard(
                            "GESTORES",
                            "04",
                            "Gestores cadastrados"
                    ),
                    createMetricCard(
                            "TRABALHOS",
                            "28",
                            "Em acompanhamento"
                    ),
                    createMetricCard(
                            "RELATÓRIOS",
                            "09",
                            "Disponíveis para consulta"
                    )
            );
        }

        VBox activities = buildRecentActivities();

        VBox dashboard = new VBox(
                22,
                heading,
                metrics,
                activities
        );

        dashboard.getStyleClass().add("dashboard-container");

        contentContainer.getChildren().add(dashboard);
    }

    private String getDashboardDescription() {

        return switch (currentRole) {

            case FUNCIONARIO ->
                    "Acompanhe seus trabalhos, requisições e atividades.";

            case GESTOR ->
                    "Acompanhe sua equipe e o andamento dos trabalhos.";

            case DIRETOR ->
                    "Acompanhe os indicadores e resultados da organização.";
        };
    }

    private VBox createMetricCard(
            String title,
            String value,
            String description
    ) {

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("metric-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("metric-value");

        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("metric-description");
        descriptionLabel.setWrapText(true);

        VBox card = new VBox(
                12,
                titleLabel,
                valueLabel,
                descriptionLabel
        );

        card.getStyleClass().add("metric-card");

        HBox.setHgrow(card, Priority.ALWAYS);
        card.setMaxWidth(Double.MAX_VALUE);

        return card;
    }

    private VBox buildRecentActivities() {

        Label title = new Label(
                currentRole == Role.DIRETOR
                        ? "Visão geral dos trabalhos"
                        : "Atividades recentes"
        );

        title.getStyleClass().add("section-title");

        VBox activityList = new VBox(0);
        activityList.getStyleClass().add("activity-list");

        activityList.getChildren().addAll(
                createActivityRow(
                        "Atualização do projeto",
                        "Atividade atualizada recentemente",
                        "Em andamento"
                ),
                createActivityRow(
                        "Revisão de documentação",
                        "Documentação revisada",
                        "Concluído"
                ),
                createActivityRow(
                        "Planejamento semanal",
                        "Atividade aguardando atualização",
                        "Pendente"
                )
        );

        VBox section = new VBox(15, title, activityList);
        section.getStyleClass().add("activity-section");

        return section;
    }

    private HBox createActivityRow(
            String title,
            String description,
            String status
    ) {

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("activity-title");

        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("activity-description");

        VBox information = new VBox(5, titleLabel, descriptionLabel);

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Label statusLabel = new Label(status);
        statusLabel.getStyleClass().add("activity-status");

        HBox row = new HBox(
                12,
                information,
                spacer,
                statusLabel
        );

        row.setAlignment(javafx.geometry.Pos.CENTER_LEFT);
        row.getStyleClass().add("activity-row");

        return row;
    }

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

        sessionTimeline.setCycleCount(Timeline.INDEFINITE);
        sessionTimeline.play();
    }

    private void updateSessionTime() {

        if (sessionStart == null) {
            return;
        }

        long elapsed = Instant.now().getEpochSecond()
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

    @FXML
    private void handleLogout() throws IOException {

        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/login/login.fxml")
        );

        Parent loginRoot = loader.load();

        if (sessionTimeline != null) {
            sessionTimeline.stop();
        }

        Session.end();

        currentUser = null;
        currentRole = null;
        sessionStart = null;

        Stage stage = (Stage) workspaceRoot.getScene().getWindow();

        stage.setScene(new Scene(loginRoot));
        stage.setTitle("Plataforma Corporativa - Login");
        stage.centerOnScreen();
        stage.setMaximized(false);
    }
}
