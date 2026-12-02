package br.com.plataforma.workspace.employee.controller;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.ui.ActivityHistoryDialog;
import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.login.model.User;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;
import br.com.plataforma.work.model.Work;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.ColumnConstraints;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class EmployeeWorkspaceController {

    @javafx.fxml.FXML
    private BorderPane pageContainer;

    private ServiceContainer serviceContainer;
    private User currentUser;
    private Employee currentEmployee;

    private String currentPage = "Dashboard";

    private static final String BACKGROUND = "#0B1120";
    private static final String PANEL = "#111C2D";
    private static final String PANEL_LIGHT = "#17263A";
    private static final String BORDER = "#26364C";
    private static final String TEXT = "#F1F5FB";
    private static final String MUTED = "#8FA5BD";
    private static final String CYAN = "#45D5F2";
    private static final String GREEN = "#22C55E";
    private static final String ORANGE = "#F59E0B";
    private static final String RED = "#F87171";

    private static final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // =========================================================
    // INITIALIZATION
    // =========================================================

    public void setServiceContainer(ServiceContainer serviceContainer) {
        if (serviceContainer == null) {
            throw new IllegalArgumentException(
                    "ServiceContainer não pode ser nulo."
            );
        }

        this.serviceContainer = serviceContainer;
    }

    public void setUser(User user) {
        if (user == null || user.getEmployee() == null) {
            throw new IllegalArgumentException("Usuário inválido.");
        }

        if (serviceContainer == null) {
            throw new IllegalStateException(
                    "Os serviços precisam ser configurados antes do usuário."
            );
        }

        this.currentUser = user;
        this.currentEmployee = user.getEmployee();

        showPage("Dashboard");
    }

    // =========================================================
    // NAVIGATION
    // =========================================================

    public void showPage(String page) {
        if (page == null) {
            return;
        }

        currentPage = page;

        switch (page) {
            case "Dashboard" -> showDashboard();
            case "Meus trabalhos" -> showMyWorks();
            case "Requisições" -> showRequests();
            case "Meu grupo" -> showMyTeam();
            default -> showDashboard();
        }
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard() {
        VBox root = createPage();

        root.getChildren().add(createPageHeader(
                "Olá, " + currentEmployee.getName() + "!",
                "Aqui está o resumo das suas atividades e dos trabalhos da sua equipe."
        ));

        try {
            List<Activity> activities = getActivities();

            long pending = countByStatus(
                    activities,
                    Activity.Status.PENDENTE
            );
            long inProgress = countByStatus(
                    activities,
                    Activity.Status.EM_ANDAMENTO
            );
            long completed = countByStatus(
                    activities,
                    Activity.Status.CONCLUIDA
            );

            HBox metrics = new HBox(14);
            metrics.getChildren().addAll(
                    createMetricCard("Atribuídas", String.valueOf(activities.size()), CYAN),
                    createMetricCard("Pendentes", String.valueOf(pending), ORANGE),
                    createMetricCard("Em andamento", String.valueOf(inProgress), CYAN),
                    createMetricCard("Concluídas", String.valueOf(completed), GREEN)
            );
            root.getChildren().add(metrics);

            VBox attentionCard = createCard();
            attentionCard.getChildren().addAll(
                    createSectionTitle("Acompanhe de perto"),
                    createSubtitle(
                            "Atividades em andamento ou com prazo mais próximo."
                    )
            );

            List<Activity> attention = new ArrayList<>(activities.stream()
                    .filter(activity -> activity.getStatus() == Activity.Status.PENDENTE
                            || activity.getStatus() == Activity.Status.EM_ANDAMENTO)
                    .toList());

            attention.sort(Comparator
                    .comparing(Activity::getDeadline,
                            Comparator.nullsLast(Comparator.naturalOrder()))
                    .thenComparing(Activity::getTitle,
                            Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)));

            if (attention.isEmpty()) {
                attentionCard.getChildren().add(
                        createEmptyMessage(
                                "Nenhuma atividade pendente. Seu painel está em dia!"
                        )
                );
            } else {
                attention.stream()
                        .limit(5)
                        .forEach(activity -> attentionCard.getChildren().add(
                                createActivityCard(activity)
                        ));
            }

            root.getChildren().add(attentionCard);

            VBox recentCard = createCard();
            recentCard.getChildren().addAll(
                    createSectionTitle("Atividades concluídas"),
                    createSubtitle(
                            "Veja o que já foi finalizado e consulte o histórico quando precisar."
                    )
            );

            List<Activity> finished = activities.stream()
                    .filter(activity -> activity.getStatus() == Activity.Status.CONCLUIDA)
                    .limit(4)
                    .toList();

            if (finished.isEmpty()) {
                recentCard.getChildren().add(
                        createEmptyMessage("Você ainda não concluiu atividades atribuídas.")
                );
            } else {
                finished.forEach(activity -> recentCard.getChildren().add(
                        createActivityCard(activity)
                ));
            }

            root.getChildren().add(recentCard);

        } catch (Exception e) {
            root.getChildren().add(createErrorCard(
                    "Não foi possível carregar o dashboard: " + safeMessage(e)
            ));
        }

        setContent(root);
    }

    // =========================================================
    // MY WORKS
    // =========================================================

    private void showMyWorks() {
        VBox root = createPage();
        root.getChildren().add(createPageHeader(
                "Meus trabalhos",
                "Acompanhe o progresso dos trabalhos e abra as atividades quando precisar."
        ));

        try {
            List<Activity> activities = getActivities();
            Map<Integer, List<Activity>> grouped = new LinkedHashMap<>();

            for (Activity activity : activities) {
                grouped.computeIfAbsent(
                        activity.getWorkId(),
                        ignored -> new ArrayList<>()
                ).add(activity);
            }

            if (grouped.isEmpty()) {
                root.getChildren().add(createEmptyCard(
                        "Você ainda não possui atividades atribuídas."
                ));
                setContent(root);
                return;
            }

            GridPane worksGrid = new GridPane();
            worksGrid.setHgap(14);
            worksGrid.setVgap(14);
            worksGrid.setMaxWidth(Double.MAX_VALUE);

            for (int column = 0; column < 2; column++) {
                ColumnConstraints constraints = new ColumnConstraints();
                constraints.setPercentWidth(50);
                constraints.setHgrow(Priority.ALWAYS);
                constraints.setFillWidth(true);
                constraints.setMinWidth(0);
                worksGrid.getColumnConstraints().add(constraints);
            }

            int index = 0;

            for (Map.Entry<Integer, List<Activity>> entry : grouped.entrySet()) {
                Work work = serviceContainer.getWorkService()
                        .findWorkById(entry.getKey());
                List<Activity> workActivities = entry.getValue();

                VBox workCard = new VBox(9);
                workCard.setPadding(new Insets(15));
                workCard.setMinWidth(0);
                workCard.setMaxWidth(Double.MAX_VALUE);
                workCard.setStyle(
                        "-fx-background-color: " + PANEL + ";"
                                + "-fx-background-radius: 11px;"
                                + "-fx-border-color: " + BORDER + ";"
                                + "-fx-border-radius: 11px;"
                );

                HBox heading = new HBox(8);
                heading.setAlignment(Pos.CENTER_LEFT);

                Label workTitle = createLabel(work.getTitle(), 15, true, TEXT);
                workTitle.setWrapText(true);
                HBox.setHgrow(workTitle, Priority.ALWAYS);

                heading.getChildren().addAll(
                        workTitle,
                        createWorkStatusBadge(work.getStatus())
                );

                Label workMeta = createSubtitle(
                        "#" + work.getId()
                                + "  •  " + getTeamName(work.getTeamId())
                                + "  •  Prazo: " + formatDate(work.getDeadline())
                );

                workCard.getChildren().addAll(heading, workMeta);

                String description = work.getDescription();
                if (description != null && !description.isBlank()) {
                    Label workDescription = createSubtitle(description);
                    workDescription.setMaxHeight(34);
                    workDescription.setWrapText(true);
                    workCard.getChildren().add(workDescription);
                }

                long completed = countByStatus(
                        workActivities,
                        Activity.Status.CONCLUIDA
                );
                long relevant = workActivities.stream()
                        .filter(activity -> activity.getStatus() != Activity.Status.CANCELADA)
                        .count();
                double progress = relevant == 0
                        ? 0
                        : completed / (double) relevant;

                HBox progressHeader = new HBox(8);
                progressHeader.setAlignment(Pos.CENTER_LEFT);

                Label progressText = createLabel(
                        String.format("%.0f%% concluído", progress * 100),
                        11,
                        true,
                        GREEN
                );

                Label activityCount = createSubtitle(
                        workActivities.size() + " atividade(s)"
                );

                Region progressSpacer = new Region();
                HBox.setHgrow(progressSpacer, Priority.ALWAYS);
                progressHeader.getChildren().addAll(
                        progressText,
                        progressSpacer,
                        activityCount
                );

                ProgressBar progressBar = new ProgressBar(progress);
                progressBar.setMaxWidth(Double.MAX_VALUE);
                progressBar.setPrefHeight(7);
                progressBar.setStyle("-fx-accent: " + GREEN + ";");

                VBox activityList = new VBox(7);
                activityList.setVisible(false);
                activityList.setManaged(false);

                for (Activity activity : workActivities) {
                    activityList.getChildren().add(
                            createCompactActivityRow(activity)
                    );
                }

                Button toggleActivities = createSecondaryButton(
                        "Ver atividades (" + workActivities.size() + ")"
                );
                toggleActivities.setMaxWidth(Double.MAX_VALUE);
                toggleActivities.setOnAction(event -> {
                    boolean showActivities = !activityList.isVisible();
                    activityList.setVisible(showActivities);
                    activityList.setManaged(showActivities);
                    toggleActivities.setText(
                            showActivities
                                    ? "Ocultar atividades"
                                    : "Ver atividades (" + workActivities.size() + ")"
                    );
                });

                workCard.getChildren().addAll(
                        progressHeader,
                        progressBar,
                        createDivider(),
                        toggleActivities,
                        activityList
                );

                GridPane.setHgrow(workCard, Priority.ALWAYS);
                GridPane.setFillWidth(workCard, true);
                worksGrid.add(workCard, index % 2, index / 2);
                index++;
            }

            root.getChildren().add(worksGrid);

        } catch (Exception e) {
            root.getChildren().add(createErrorCard(
                    "Não foi possível carregar seus trabalhos: " + safeMessage(e)
            ));
        }

        setContent(root);
    }

    private VBox createCompactActivityRow(Activity activity) {
        VBox row = new VBox(6);
        row.setPadding(new Insets(9));
        row.setStyle(
                "-fx-background-color: " + PANEL_LIGHT + ";"
                        + "-fx-background-radius: 8px;"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 8px;"
        );

        HBox heading = new HBox(8);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label title = createLabel(activity.getTitle(), 12, true, TEXT);
        title.setWrapText(true);
        HBox.setHgrow(title, Priority.ALWAYS);

        heading.getChildren().addAll(
                title,
                createStatusBadge(activity.getStatus())
        );

        HBox actions = new HBox(7);
        actions.setAlignment(Pos.CENTER_LEFT);

        Label deadline = createSubtitle(
                "Prazo: " + formatDate(activity.getDeadline())
                        + (isOverdue(activity) ? "  •  Atrasada" : "")
        );
        if (isOverdue(activity)) {
            deadline.setStyle(
                    "-fx-text-fill: " + RED + "; -fx-font-size: 10px;"
            );
        }

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        Button historyButton = createSecondaryButton("Histórico");
        historyButton.setOnAction(event -> openActivityHistory(activity));

        actions.getChildren().addAll(deadline, spacer, historyButton);

        Button statusButton = createStatusActionButton(activity);
        if (statusButton != null) {
            statusButton.setText(
                    activity.getStatus() == Activity.Status.PENDENTE
                            ? "Iniciar"
                            : "Concluir"
            );
            actions.getChildren().add(statusButton);
        }

        row.getChildren().addAll(heading, actions);
        return row;
    }

    private Label createWorkStatusBadge(Work.Status status) {
        String color = switch (status) {
            case PLANEJADO -> MUTED;
            case EM_ANDAMENTO -> CYAN;
            case CONCLUIDO -> GREEN;
            case CANCELADO -> RED;
        };

        Label badge = createLabel(formatWorkStatus(status), 9, true, color);
        badge.setPadding(new Insets(5, 8, 5, 8));
        badge.setStyle(
                "-fx-text-fill: " + color + ";"
                        + "-fx-font-size: 9px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-color: " + color + "22;"
                        + "-fx-background-radius: 20px;"
        );
        return badge;
    }

    private String formatWorkStatus(Work.Status status) {
        return switch (status) {
            case PLANEJADO -> "Planejado";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDO -> "Concluído";
            case CANCELADO -> "Cancelado";
        };
    }

    // =========================================================
    // REQUESTS TO HR
    // =========================================================

    private void showRequests() {
        VBox root = createPage();
        root.getChildren().add(createPageHeader(
                "Requisições",
                "Entre em contato com o RH para comunicar uma situação ou solicitar suporte."
        ));

        VBox communicationCard = createCard();
        communicationCard.getChildren().addAll(
                createSectionTitle("Comunicação com o RH"),
                createSubtitle(
                        "Descreva sua solicitação com clareza. O registro ficará salvo no sistema "
                                + "e o encaminhamento ao RH é simulado nesta versão."
                )
        );

        HBox employeeInfo = new HBox(12);
        employeeInfo.setAlignment(Pos.CENTER_LEFT);
        employeeInfo.getChildren().addAll(
                createInfoChip("FUNCIONÁRIO", currentEmployee.getName()),
                createInfoChip("E-MAIL", currentEmployee.getEmail())
        );

        Button openFormButton = createPrimaryButton("Nova comunicação");
        openFormButton.setOnAction(event -> openRequestDialog());

        communicationCard.getChildren().addAll(
                employeeInfo,
                createDivider(),
                openFormButton
        );

        VBox instructionsCard = createCard();
        instructionsCard.getChildren().addAll(
                createSectionTitle("O que acontece depois do envio?"),
                createSubtitle("1. Sua mensagem é validada com os dados da sua sessão."),
                createSubtitle("2. O registro é armazenado no banco da aplicação."),
                createSubtitle("3. O sistema simula o encaminhamento ao RH no console.")
        );

        root.getChildren().addAll(communicationCard, instructionsCard);
        setContent(root);
    }

    private void openRequestDialog() {
        Stage stage = createModalStage("Nova comunicação com o RH");
        VBox modal = createModalRoot(610, 570);

        modal.getChildren().addAll(
                createLabel("Fale com o RH", 21, true, TEXT),
                createSubtitle(
                        "A mensagem será registrada em nome de "
                                + currentEmployee.getName() + "."
                )
        );

        VBox senderCard = new VBox(5);
        senderCard.setPadding(new Insets(12));
        senderCard.setStyle(
                "-fx-background-color: " + PANEL_LIGHT + ";"
                        + "-fx-background-radius: 8px;"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 8px;"
        );
        senderCard.getChildren().addAll(
                createLabel(currentEmployee.getName(), 13, true, TEXT),
                createSubtitle(currentEmployee.getEmail())
        );

        Label messageLabel = createLabel("Sua mensagem", 12, true, TEXT);
        TextArea messageArea = new TextArea();
        messageArea.setPromptText(
                "Explique o que aconteceu ou qual suporte você precisa..."
        );
        messageArea.setWrapText(true);
        messageArea.setPrefRowCount(8);
        messageArea.setMaxHeight(Double.MAX_VALUE);
        styleModalTextArea(messageArea);
        VBox.setVgrow(messageArea, Priority.ALWAYS);

        Label feedback = createSubtitle(" ");
        feedback.setWrapText(true);

        Button cancelButton = createSecondaryButton("Cancelar");
        Button sendButton = createPrimaryButton("Enviar ao RH");

        HBox actions = new HBox(10, cancelButton, sendButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        cancelButton.setOnAction(event -> stage.close());
        sendButton.setOnAction(event -> {
            String message = messageArea.getText() == null
                    ? ""
                    : messageArea.getText().trim();

            if (message.isBlank()) {
                feedback.setText("Escreva uma mensagem antes de enviar.");
                feedback.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 11px;");
                messageArea.requestFocus();
                return;
            }

            if (message.length() > 4000) {
                feedback.setText("A mensagem deve ter no máximo 4.000 caracteres.");
                feedback.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 11px;");
                messageArea.requestFocus();
                return;
            }

            sendButton.setDisable(true);
            try {
                serviceContainer.getErrorReportService().submitReport(
                        currentEmployee.getName(),
                        currentEmployee.getEmail(),
                        message
                );

                stage.close();
                showStyledMessage(
                        "Comunicação registrada",
                        "Sua mensagem foi salva no sistema. "
                                + "O encaminhamento ao RH é simulado nesta versão."
                );

            } catch (Exception e) {
                feedback.setText(safeMessage(e));
                feedback.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 11px;");
                sendButton.setDisable(false);
            }
        });

        modal.getChildren().addAll(
                senderCard,
                messageLabel,
                messageArea,
                feedback,
                new Region(),
                actions
        );

        stage.setScene(new Scene(modal));
        stage.showAndWait();
    }

    // =========================================================
    // MY TEAM
    // =========================================================

    private void showMyTeam() {
        VBox root = createPage();
        root.getChildren().add(createPageHeader(
                "Meu grupo",
                "Conheça o gestor e os colegas que fazem parte das suas equipes."
        ));

        try {
            List<Team> teams = serviceContainer.getTeamService()
                    .findTeamsByEmployee(currentEmployee.getId());

            if (teams.isEmpty()) {
                root.getChildren().add(createEmptyCard(
                        "Você ainda não está vinculado a nenhuma equipe."
                ));
                setContent(root);
                return;
            }

            for (Team team : teams) {
                VBox teamCard = createCard();
                teamCard.getChildren().addAll(
                        createLabel(team.getName(), 19, true, TEXT),
                        createSubtitle(
                                team.getDescription() == null
                                        || team.getDescription().isBlank()
                                        ? "Equipe sem descrição."
                                        : team.getDescription()
                        ),
                        createDivider(),
                        createSectionTitle("Gestor responsável")
                );

                Employee manager = serviceContainer.getEmployeeService()
                        .findEmployeeById(team.getManagerEmployeeId());
                teamCard.getChildren().add(createPersonRow(manager, "Gestor"));
                teamCard.getChildren().addAll(
                        createDivider(),
                        createSectionTitle("Integrantes")
                );

                List<TeamMember> members = serviceContainer.getTeamService()
                        .findTeamMembers(team.getId());

                if (members.isEmpty()) {
                    teamCard.getChildren().add(
                            createSubtitle("Nenhum integrante cadastrado.")
                    );
                } else {
                    for (TeamMember member : members) {
                        Employee employee = serviceContainer.getEmployeeService()
                                .findEmployeeById(member.getEmployeeId());

                        teamCard.getChildren().add(createPersonRow(
                                employee,
                                employee.getId() == currentEmployee.getId()
                                        ? "Você"
                                        : "Integrante"
                        ));
                    }
                }

                root.getChildren().add(teamCard);
            }

        } catch (Exception e) {
            root.getChildren().add(createErrorCard(
                    "Não foi possível carregar os dados da equipe: " + safeMessage(e)
            ));
        }

        setContent(root);
    }

    // =========================================================
    // ACTIVITY CARDS AND STATUS
    // =========================================================

    private VBox createActivityCard(Activity activity) {
        VBox card = new VBox(9);
        card.setPadding(new Insets(14));
        card.setStyle(
                "-fx-background-color: " + PANEL_LIGHT + ";"
                        + "-fx-background-radius: 9px;"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 9px;"
        );

        HBox heading = new HBox(10);
        heading.setAlignment(Pos.CENTER_LEFT);

        Label title = createLabel(activity.getTitle(), 13, true, TEXT);
        title.setWrapText(true);
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        heading.getChildren().addAll(
                title,
                spacer,
                createStatusBadge(activity.getStatus())
        );

        String description = activity.getDescription();
        if (description != null && !description.isBlank()) {
            Label descriptionLabel = createSubtitle(description);
            descriptionLabel.setWrapText(true);
            card.getChildren().addAll(heading, descriptionLabel);
        } else {
            card.getChildren().add(heading);
        }

        Label deadline = createSubtitle(
                "Prazo: " + formatDate(activity.getDeadline())
                        + (isOverdue(activity) ? "  •  ATRASADA" : "")
        );
        if (isOverdue(activity)) {
            deadline.setStyle("-fx-text-fill: " + RED + "; -fx-font-size: 11px;");
        }

        Button historyButton = createSecondaryButton("Histórico e atualizações");
        historyButton.setOnAction(event -> openActivityHistory(activity));

        HBox actions = new HBox(9);
        actions.setAlignment(Pos.CENTER_LEFT);
        actions.getChildren().addAll(deadline, new Region());
        HBox.setHgrow(actions.getChildren().get(1), Priority.ALWAYS);
        actions.getChildren().add(historyButton);

        Button statusButton = createStatusActionButton(activity);
        if (statusButton != null) {
            actions.getChildren().add(statusButton);
        }

        card.getChildren().add(actions);
        return card;
    }

    private Button createStatusActionButton(Activity activity) {
        String text;
        Activity.Status newStatus;

        if (activity.getStatus() == Activity.Status.PENDENTE) {
            text = "Iniciar atividade";
            newStatus = Activity.Status.EM_ANDAMENTO;
        } else if (activity.getStatus() == Activity.Status.EM_ANDAMENTO) {
            text = "Concluir atividade";
            newStatus = Activity.Status.CONCLUIDA;
        } else {
            return null;
        }

        Activity.Status targetStatus = newStatus;
        Button button = createPrimaryButton(text);
        button.setOnAction(event -> changeActivityStatus(activity, targetStatus));
        return button;
    }

    private void changeActivityStatus(
            Activity activity,
            Activity.Status newStatus
    ) {
        try {
            serviceContainer.getActivityService().updateStatusByEmployee(
                    activity.getId(),
                    currentEmployee.getId(),
                    newStatus
            );
            showPage(currentPage);
        } catch (Exception e) {
            showStyledMessage("Não foi possível atualizar", safeMessage(e));
        }
    }

    private void openActivityHistory(Activity activity) {
        try {
            ActivityHistoryDialog.show(
                    pageContainer.getScene().getWindow(),
                    activity,
                    currentUser,
                    serviceContainer
            );
        } catch (Exception e) {
            showStyledMessage(
                    "Erro ao abrir histórico",
                    safeMessage(e)
            );
        }
    }

    // =========================================================
    // DATA ACCESS / FORMATTING
    // =========================================================

    private List<Activity> getActivities() throws Exception {
        return serviceContainer.getActivityService()
                .findActivitiesByEmployee(currentEmployee.getId());
    }

    private long countByStatus(
            List<Activity> activities,
            Activity.Status status
    ) {
        return activities.stream()
                .filter(activity -> activity.getStatus() == status)
                .count();
    }

    private String getTeamName(int teamId) throws Exception {
        Team team = serviceContainer.getTeamService().findTeamById(teamId);
        return team.getName();
    }

    private String formatDate(LocalDate date) {
        return date == null ? "Sem prazo" : date.format(DATE_FORMAT);
    }

    private boolean isOverdue(Activity activity) {
        return activity.getDeadline() != null
                && activity.getDeadline().isBefore(LocalDate.now())
                && activity.getStatus() != Activity.Status.CONCLUIDA
                && activity.getStatus() != Activity.Status.CANCELADA;
    }

    private String safeMessage(Exception exception) {
        return exception.getMessage() == null || exception.getMessage().isBlank()
                ? "Ocorreu um erro inesperado."
                : exception.getMessage();
    }

    // =========================================================
    // UI COMPONENTS
    // =========================================================

    private VBox createPage() {
        VBox root = new VBox(18);
        root.setFillWidth(true);
        return root;
    }

    private VBox createPageHeader(String title, String description) {
        VBox header = new VBox(7);
        header.getChildren().addAll(
                createLabel(title, 25, true, TEXT),
                createSubtitle(description)
        );
        return header;
    }

    private VBox createCard() {
        VBox card = new VBox(13);
        card.setPadding(new Insets(20));
        card.setStyle(
                "-fx-background-color: " + PANEL + ";"
                        + "-fx-background-radius: 12px;"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 12px;"
        );
        return card;
    }

    private VBox createMetricCard(String title, String value, String color) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(17));
        card.setMinWidth(130);
        card.setMaxWidth(Double.MAX_VALUE);
        HBox.setHgrow(card, Priority.ALWAYS);
        card.setStyle(
                "-fx-background-color: " + PANEL + ";"
                        + "-fx-background-radius: 11px;"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 11px;"
        );
        card.getChildren().addAll(
                createLabel(title.toUpperCase(), 10, true, MUTED),
                createLabel(value, 27, true, color)
        );
        return card;
    }

    private Label createSectionTitle(String text) {
        return createLabel(text, 16, true, TEXT);
    }

    private Label createSubtitle(String text) {
        Label label = createLabel(text, 12, false, MUTED);
        label.setWrapText(true);
        return label;
    }

    private Label createLabel(
            String text,
            int size,
            boolean bold,
            String color
    ) {
        Label label = new Label(text == null ? "" : text);
        label.setWrapText(true);
        label.setStyle(
                "-fx-text-fill: " + color + ";"
                        + "-fx-font-size: " + size + "px;"
                        + (bold ? "-fx-font-weight: bold;" : "")
        );
        return label;
    }

    private Label createInfoChip(String label, String value) {
        Label chip = createLabel(
                label + "   " + (value == null ? "-" : value),
                11,
                true,
                CYAN
        );
        chip.setPadding(new Insets(8, 11, 8, 11));
        chip.setStyle(
                "-fx-text-fill: " + CYAN + ";"
                        + "-fx-font-size: 11px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-color: #153047;"
                        + "-fx-background-radius: 7px;"
        );
        return chip;
    }

    private Region createDivider() {
        Region divider = new Region();
        divider.setMinHeight(1);
        divider.setPrefHeight(1);
        divider.setMaxHeight(1);
        divider.setStyle("-fx-background-color: " + BORDER + ";");
        return divider;
    }

    private VBox createEmptyCard(String message) {
        VBox card = createCard();
        card.getChildren().add(createEmptyMessage(message));
        return card;
    }

    private Label createEmptyMessage(String message) {
        Label label = createSubtitle(message);
        label.setPadding(new Insets(14, 3, 14, 3));
        return label;
    }

    private VBox createErrorCard(String message) {
        VBox card = createCard();
        card.getChildren().add(createLabel(message, 12, false, RED));
        return card;
    }

    private Label createStatusBadge(Activity.Status status) {
        String color = switch (status) {
            case PENDENTE -> ORANGE;
            case EM_ANDAMENTO -> CYAN;
            case CONCLUIDA -> GREEN;
            case CANCELADA -> RED;
        };

        Label badge = createLabel(formatStatus(status), 10, true, color);
        badge.setPadding(new Insets(5, 9, 5, 9));
        badge.setStyle(
                "-fx-text-fill: " + color + ";"
                        + "-fx-font-size: 10px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-color: " + color + "22;"
                        + "-fx-background-radius: 20px;"
        );
        return badge;
    }

    private String formatStatus(Activity.Status status) {
        return switch (status) {
            case PENDENTE -> "Pendente";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDA -> "Concluída";
            case CANCELADA -> "Cancelada";
        };
    }

    private HBox createPersonRow(Employee employee, String subtitle) {
        VBox details = new VBox(3);
        details.getChildren().addAll(
                createLabel(employee.getName(), 13, true, TEXT),
                createSubtitle(
                        subtitle + "  •  ID " + employee.getId()
                                + "  •  " + employee.getEmail()
                )
        );

        HBox row = new HBox(details);
        row.setAlignment(Pos.CENTER_LEFT);
        row.setPadding(new Insets(9, 0, 9, 0));
        return row;
    }

    private Button createPrimaryButton(String text) {
        Button button = new Button(text);
        button.setStyle(
                "-fx-background-color: #0891B2;"
                        + "-fx-text-fill: white;"
                        + "-fx-font-size: 11px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 13px;"
                        + "-fx-cursor: hand;"
        );
        return button;
    }

    private Button createSecondaryButton(String text) {
        Button button = new Button(text);
        button.setStyle(
                "-fx-background-color: #24364B;"
                        + "-fx-text-fill: #E8EEF5;"
                        + "-fx-font-size: 11px;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 13px;"
                        + "-fx-cursor: hand;"
        );
        return button;
    }

    private void setContent(VBox content) {
        pageContainer.setStyle("-fx-background-color: transparent;");
        pageContainer.setCenter(content);
    }

    // =========================================================
    // MODALS
    // =========================================================

    private Stage createModalStage(String title) {
        Stage stage = new Stage();
        stage.setTitle(title);
        stage.setMinWidth(520);
        stage.setMinHeight(400);
        stage.setResizable(true);

        if (pageContainer.getScene() != null
                && pageContainer.getScene().getWindow() != null) {
            stage.initOwner(pageContainer.getScene().getWindow());
            stage.initModality(Modality.WINDOW_MODAL);
        } else {
            stage.initModality(Modality.APPLICATION_MODAL);
        }

        return stage;
    }

    private VBox createModalRoot(double width, double height) {
        VBox root = new VBox(14);
        root.setPadding(new Insets(24));
        root.setPrefSize(width, height);
        root.setStyle(
                "-fx-background-color: " + BACKGROUND + ";"
                        + "-fx-border-color: " + BORDER + ";"
        );
        return root;
    }

    private void styleModalTextArea(TextArea area) {
        area.setStyle(
                "-fx-control-inner-background: #1E293B;"
                        + "-fx-text-fill: " + TEXT + ";"
                        + "-fx-prompt-text-fill: " + MUTED + ";"
                        + "-fx-highlight-fill: #0E7490;"
                        + "-fx-highlight-text-fill: white;"
                        + "-fx-border-color: #3B4D63;"
                        + "-fx-border-radius: 7px;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-font-size: 12px;"
        );
    }

    private void showStyledMessage(String title, String message) {
        Stage stage = createModalStage(title);
        stage.setResizable(false);
        VBox root = createModalRoot(450, 240);

        Label heading = createLabel(title, 18, true, TEXT);
        Label body = createSubtitle(message);
        body.setStyle("-fx-text-fill: #CBD5E1; -fx-font-size: 12px;");

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Button close = createPrimaryButton("Entendi");
        close.setOnAction(event -> stage.close());
        HBox actions = new HBox(close);
        actions.setAlignment(Pos.CENTER_RIGHT);

        root.getChildren().addAll(heading, body, spacer, actions);
        stage.setScene(new Scene(root));
        stage.showAndWait();
    }
}
