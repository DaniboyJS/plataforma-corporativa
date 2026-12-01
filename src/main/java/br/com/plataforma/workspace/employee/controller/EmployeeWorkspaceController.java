package br.com.plataforma.workspace.employee.controller;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.team.model.TeamMember;
import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.login.model.User;

import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.geometry.Insets;

import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class EmployeeWorkspaceController {

    @FXML
    private BorderPane pageContainer;

    private ServiceContainer serviceContainer;
    private User currentUser;
    private Employee currentEmployee;

    private String currentPage = "Dashboard";

    private final String BACKGROUND = "#0f172a";
    private final String CARD = "#1e293b";
    private final String CARD_LIGHT = "#263449";
    private final String TEXT = "#f1f5f9";
    private final String MUTED = "#94a3b8";
    private final String ACCENT = "#38bdf8";
    private final String GREEN = "#22c55e";
    private final String ORANGE = "#f59e0b";
    private final String RED = "#ef4444";

    private final DateTimeFormatter DATE_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    // =========================================================
    // INITIALIZATION
    // =========================================================

    public void setServiceContainer(
            ServiceContainer serviceContainer
    ) {
        this.serviceContainer = serviceContainer;
    }

    public void setUser(User user) {

        if (user == null || user.getEmployee() == null) {
            throw new IllegalArgumentException(
                    "Usuário inválido."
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

        currentPage = page;

        switch (page) {

            case "Dashboard" ->
                    showDashboard();

            case "Meus trabalhos" ->
                    showMyWorks();

            case "Requisições" ->
                    showRequests();

            case "Meu grupo" ->
                    showMyTeam();

            default ->
                    showDashboard();
        }
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    private void showDashboard() {

        VBox root = createPage();

        root.getChildren().add(
                createPageHeader(
                        "Olá, " + currentEmployee.getName(),
                        "Acompanhe suas atividades e o andamento dos trabalhos."
                )
        );

        try {

            List<Activity> activities =
                    getActivities();

            long pending = activities.stream()
                    .filter(a -> a.getStatus() == Activity.Status.PENDENTE)
                    .count();

            long inProgress = activities.stream()
                    .filter(a -> a.getStatus() == Activity.Status.EM_ANDAMENTO)
                    .count();

            long completed = activities.stream()
                    .filter(a -> a.getStatus() == Activity.Status.CONCLUIDA)
                    .count();

            long canceled = activities.stream()
                    .filter(a -> a.getStatus() == Activity.Status.CANCELADA)
                    .count();

            HBox cards = new HBox(16);

            cards.getChildren().addAll(
                    createStatCard(
                            "Minhas atividades",
                            String.valueOf(activities.size()),
                            ACCENT
                    ),
                    createStatCard(
                            "Pendentes",
                            String.valueOf(pending),
                            ORANGE
                    ),
                    createStatCard(
                            "Em andamento",
                            String.valueOf(inProgress),
                            ACCENT
                    ),
                    createStatCard(
                            "Concluídas",
                            String.valueOf(completed),
                            GREEN
                    )
            );

            cards.setFillHeight(true);

            root.getChildren().add(cards);

            VBox deadlines = createCard();

            Label deadlinesTitle = createLabel(
                    "Atividades recentes",
                    18,
                    true
            );

            deadlines.getChildren().add(deadlinesTitle);

            List<Activity> relevantActivities = activities.stream()
                    .filter(a ->
                            a.getStatus() != Activity.Status.CONCLUIDA
                            && a.getStatus() != Activity.Status.CANCELADA
                    )
                    .sorted((a, b) -> {

                        if (a.getDeadline() == null) {
                            return 1;
                        }

                        if (b.getDeadline() == null) {
                            return -1;
                        }

                        return a.getDeadline().compareTo(
                                b.getDeadline()
                        );
                    })
                    .limit(8)
                    .toList();

            if (relevantActivities.isEmpty()) {

                deadlines.getChildren().add(
                        createLabel(
                                "Você não possui atividades pendentes.",
                                14,
                                false
                        )
                );

            } else {

                for (Activity activity : relevantActivities) {

                    deadlines.getChildren().add(
                            createActivityRow(activity)
                    );
                }
            }

            root.getChildren().add(deadlines);

            VBox summary = createCard();

            summary.getChildren().add(
                    createLabel(
                            "Resumo",
                            18,
                            true
                    )
            );

            summary.getChildren().add(
                    createLabel(
                            "Você possui " + pending
                                    + " atividade(s) pendente(s), "
                                    + inProgress
                                    + " em andamento e "
                                    + completed
                                    + " concluída(s).",
                            14,
                            false
                    )
            );

            root.getChildren().add(summary);

        } catch (Exception e) {

            root.getChildren().add(
                    createErrorCard(
                            "Não foi possível carregar seu dashboard."
                    )
            );
        }

        setContent(root);
    }

    // =========================================================
    // MY WORKS
    // =========================================================

    private void showMyWorks() {

        VBox root = createPage();

        root.getChildren().add(
                createPageHeader(
                        "Meus trabalhos",
                        "Consulte os trabalhos nos quais você está envolvido."
                )
        );

        try {

            List<Activity> activities = getActivities();

            Map<Integer, List<Activity>> grouped =
                    activities.stream()
                            .collect(Collectors.groupingBy(
                                    Activity::getWorkId
                            ));

            if (grouped.isEmpty()) {

                root.getChildren().add(
                        createEmptyCard(
                                "Você ainda não possui atividades atribuídas."
                        )
                );

            } else {

                for (Map.Entry<Integer, List<Activity>> entry
                        : grouped.entrySet()) {

                    int workId = entry.getKey();

                    List<Activity> workActivities =
                            entry.getValue();

                    VBox workCard = createCard();

                    HBox header = new HBox();

                    VBox information = new VBox(5);

                    information.getChildren().addAll(
                            createLabel(
                                    "Trabalho #" + workId,
                                    18,
                                    true
                            ),
                            createLabel(
                                    workActivities.size()
                                            + " atividade(s) atribuída(s)",
                                    13,
                                    false
                            )
                    );

                    Region spacer = new Region();

                    HBox.setHgrow(
                            spacer,
                            Priority.ALWAYS
                    );

                    long completed = workActivities.stream()
                            .filter(a ->
                                    a.getStatus()
                                            == Activity.Status.CONCLUIDA
                            )
                            .count();

                    double progress =
                            workActivities.isEmpty()
                                    ? 0
                                    : (double) completed
                                    / workActivities.size();

                    Label progressLabel = createLabel(
                            String.format(
                                    "%.0f%% concluído",
                                    progress * 100
                            ),
                            13,
                            true
                    );

                    header.getChildren().addAll(
                            information,
                            spacer,
                            progressLabel
                    );

                    ProgressBar progressBar =
                            new ProgressBar(progress);

                    progressBar.setMaxWidth(Double.MAX_VALUE);

                    progressBar.setStyle(
                            "-fx-accent: " + GREEN + ";"
                    );

                    workCard.getChildren().addAll(
                            header,
                            progressBar
                    );

                    for (Activity activity : workActivities) {

                        workCard.getChildren().add(
                                createActivityRow(activity)
                        );
                    }

                    root.getChildren().add(workCard);
                }
            }

        } catch (Exception e) {

            root.getChildren().add(
                    createErrorCard(
                            "Não foi possível carregar seus trabalhos."
                    )
            );
        }

        setContent(root);
    }

    // =========================================================
    // REQUESTS
    // =========================================================

    private void showRequests() {

        VBox root = createPage();

        root.getChildren().add(
                createPageHeader(
                        "Requisições",
                        "Envie comunicados ou reporte problemas ao RH."
                )
        );

        VBox card = createCard();

        card.getChildren().addAll(
                createLabel(
                        "Comunicação com o RH",
                        18,
                        true
                ),
                createLabel(
                        "Utilize este espaço para registrar problemas, "
                                + "solicitações ou comunicar situações "
                                + "relacionadas ao seu trabalho.",
                        14,
                        false
                )
        );

        Button reportButton = createButton(
                "Enviar requisição",
                ACCENT
        );

        reportButton.setOnAction(event ->
                openRequestDialog()
        );

        card.getChildren().add(reportButton);

        VBox information = createCard();

        information.getChildren().addAll(
                createLabel(
                        "Como funciona?",
                        17,
                        true
                ),
                createLabel(
                        "O envio é simulado nesta versão do sistema. "
                                + "Sua mensagem será registrada "
                                + "visualmente, sem envio real de e-mail.",
                        14,
                        false
                )
        );

        root.getChildren().addAll(
                card,
                information
        );

        setContent(root);
    }

    private void openRequestDialog() {

        Dialog<String> dialog = new Dialog<>();

        dialog.setTitle("Requisição ao RH");
        dialog.setHeaderText(
                "Descreva sua solicitação"
        );

        ButtonType sendButton = new ButtonType(
                "Enviar",
                ButtonBar.ButtonData.OK_DONE
        );

        dialog.getDialogPane()
                .getButtonTypes()
                .addAll(
                        sendButton,
                        ButtonType.CANCEL
                );

        VBox content = new VBox(12);

        content.setPadding(
                new Insets(10)
        );

        TextArea messageArea = new TextArea();

        messageArea.setPromptText(
                "Digite sua mensagem..."
        );

        messageArea.setWrapText(true);

        messageArea.setPrefRowCount(6);

        content.getChildren().addAll(
                createLabel(
                        "Funcionário: "
                                + currentEmployee.getName(),
                        13,
                        false
                ),
                messageArea
        );

        dialog.getDialogPane()
                .setContent(content);

        dialog.setResultConverter(button -> {

            if (button == sendButton) {
                return messageArea.getText();
            }

            return null;
        });

        dialog.showAndWait().ifPresent(message -> {

            if (message == null || message.isBlank()) {

                showAlert(
                        Alert.AlertType.WARNING,
                        "Requisição",
                        "Digite uma mensagem antes de enviar."
                );

                return;
            }

            showAlert(
                    Alert.AlertType.INFORMATION,
                    "Requisição enviada",
                    "Sua requisição foi registrada com sucesso.\n\n"
                            + "Destinatário: RH\n"
                            + "Funcionário: "
                            + currentEmployee.getName()
                            + "\n\n"
                            + "O envio é simulado nesta versão."
            );
        });
    }

    // =========================================================
    // MY TEAM
    // =========================================================

    private void showMyTeam() {

        VBox root = createPage();

        root.getChildren().add(
                createPageHeader(
                        "Meu grupo",
                        "Consulte suas equipes e seus integrantes."
                )
        );

        try {

            List<Team> teams =
                    serviceContainer.getTeamService()
                            .findTeamsByEmployee(
                                    currentEmployee.getId()
                            );

            if (teams.isEmpty()) {

                root.getChildren().add(
                        createEmptyCard(
                                "Você ainda não está vinculado a nenhuma equipe."
                        )
                );

            } else {

                for (Team team : teams) {

                    VBox teamCard = createCard();

                    teamCard.getChildren().addAll(
                            createLabel(
                                    team.getName(),
                                    20,
                                    true
                            ),
                            createLabel(
                                    team.getDescription() == null
                                            ? "Sem descrição."
                                            : team.getDescription(),
                                    14,
                                    false
                            ),
                            createLabel(
                                    "Gestor",
                                    15,
                                    true
                            )
                    );

                    Employee manager =
                            serviceContainer.getEmployeeService()
                                    .findEmployeeById(
                                            team.getManagerEmployeeId()
                                    );

                    teamCard.getChildren().add(
                            createPersonRow(
                                    manager,
                                    "Gestor"
                            )
                    );

                    teamCard.getChildren().add(
                            createLabel(
                                    "Integrantes",
                                    15,
                                    true
                            )
                    );

                    List<TeamMember> members =
                            serviceContainer.getTeamService()
                                    .findTeamMembers(
                                            team.getId()
                                    );

                    if (members.isEmpty()) {

                        teamCard.getChildren().add(
                                createLabel(
                                        "Nenhum integrante cadastrado.",
                                        13,
                                        false
                                )
                        );

                    } else {

                        for (TeamMember member : members) {

                            Employee employee =
                                    serviceContainer.getEmployeeService()
                                            .findEmployeeById(
                                                    member.getEmployeeId()
                                            );

                            teamCard.getChildren().add(
                                    createPersonRow(
                                            employee,
                                            employee.getId()
                                                    == currentEmployee.getId()
                                                    ? "Você"
                                                    : "Integrante"
                                    )
                            );
                        }
                    }

                    root.getChildren().add(teamCard);
                }
            }

        } catch (Exception e) {

            root.getChildren().add(
                    createErrorCard(
                            "Não foi possível carregar os dados da equipe."
                    )
            );
        }

        setContent(root);
    }

    private HBox createPersonRow(
            Employee employee,
            String subtitle
    ) {

        HBox row = new HBox(12);

        row.setAlignment(
                javafx.geometry.Pos.CENTER_LEFT
        );

        VBox details = new VBox(4);

        details.getChildren().addAll(
                createLabel(
                        employee.getName(),
                        14,
                        true
                ),
                createLabel(
                        subtitle + " • ID " + employee.getId(),
                        12,
                        false
                )
        );

        row.getChildren().add(details);

        return row;
    }

    // =========================================================
    // ACTIVITIES
    // =========================================================

    private List<Activity> getActivities()
            throws SQLException {

        return serviceContainer.getActivityService()
                .findActivitiesByEmployee(
                        currentEmployee.getId()
                );
    }

    private VBox createActivityRow(
            Activity activity
    ) {

        VBox row = new VBox(8);

        row.setPadding(
                new Insets(12)
        );

        row.setStyle(
                "-fx-background-color: " + CARD_LIGHT + ";"
                        + "-fx-background-radius: 10;"
        );

        HBox header = new HBox(10);

        Label title = createLabel(
                activity.getTitle(),
                14,
                true
        );

        Region spacer = new Region();

        HBox.setHgrow(
                spacer,
                Priority.ALWAYS
        );

        Label status = createStatusLabel(
                activity.getStatus()
        );

        header.getChildren().addAll(
                title,
                spacer,
                status
        );

        row.getChildren().add(header);

        if (activity.getDescription() != null
                && !activity.getDescription().isBlank()) {

            row.getChildren().add(
                    createLabel(
                            activity.getDescription(),
                            13,
                            false
                    )
            );
        }

        HBox footer = new HBox(10);

        footer.setAlignment(
                javafx.geometry.Pos.CENTER_LEFT
        );

        Label deadline = createLabel(
                activity.getDeadline() == null
                        ? "Sem prazo definido"
                        : "Prazo: "
                        + activity.getDeadline()
                        .format(DATE_FORMAT),
                12,
                false
        );

        Region footerSpacer = new Region();

        HBox.setHgrow(
                footerSpacer,
                Priority.ALWAYS
        );

        footer.getChildren().addAll(
                deadline,
                footerSpacer
        );

        if (activity.getStatus() != Activity.Status.CONCLUIDA
                && activity.getStatus() != Activity.Status.CANCELADA) {

            Button actionButton = createButton(
                    getActionText(activity),
                    ACCENT
            );

            actionButton.setOnAction(event ->
                    changeActivityStatus(activity)
            );

            footer.getChildren().add(actionButton);
        }

        row.getChildren().add(footer);

        return row;
    }

    private String getActionText(Activity activity) {

        return switch (activity.getStatus()) {

            case PENDENTE ->
                    "Iniciar";

            case EM_ANDAMENTO ->
                    "Concluir";

            default ->
                    "";
        };
    }

    private void changeActivityStatus(
            Activity activity
    ) {

        Activity.Status newStatus;

        if (activity.getStatus()
                == Activity.Status.PENDENTE) {

            newStatus = Activity.Status.EM_ANDAMENTO;

        } else if (activity.getStatus()
                == Activity.Status.EM_ANDAMENTO) {

            newStatus = Activity.Status.CONCLUIDA;

        } else {

            return;
        }

        try {

            serviceContainer.getActivityService()
                    .updateStatusByEmployee(
                            activity.getId(),
                            currentEmployee.getId(),
                            newStatus
                    );

            showPage(currentPage);

        } catch (Exception e) {

            showAlert(
                    Alert.AlertType.ERROR,
                    "Erro",
                    e.getMessage() == null
                            ? "Não foi possível atualizar a atividade."
                            : e.getMessage()
            );
        }
    }

    // =========================================================
    // STATUS
    // =========================================================

    private Label createStatusLabel(
            Activity.Status status
    ) {

        String color = switch (status) {

            case PENDENTE ->
                    ORANGE;

            case EM_ANDAMENTO ->
                    ACCENT;

            case CONCLUIDA ->
                    GREEN;

            case CANCELADA ->
                    RED;
        };

        Label label = createLabel(
                formatStatus(status),
                12,
                true
        );

        label.setStyle(
                "-fx-text-fill: " + color + ";"
                        + "-fx-background-color: "
                        + color + "22;"
                        + "-fx-padding: 5 10 5 10;"
                        + "-fx-background-radius: 20;"
        );

        return label;
    }

    private String formatStatus(
            Activity.Status status
    ) {

        return switch (status) {

            case PENDENTE ->
                    "Pendente";

            case EM_ANDAMENTO ->
                    "Em andamento";

            case CONCLUIDA ->
                    "Concluída";

            case CANCELADA ->
                    "Cancelada";
        };
    }

    // =========================================================
    // UI COMPONENTS
    // =========================================================

    private VBox createPage() {

        VBox root = new VBox(20);

        root.setPadding(
                new Insets(24)
        );

        root.setStyle(
                "-fx-background-color: " + BACKGROUND + ";"
        );

        return root;
    }

    private VBox createPageHeader(
            String title,
            String description
    ) {

        VBox header = new VBox(8);

        header.getChildren().addAll(
                createLabel(
                        title,
                        26,
                        true
                ),
                createLabel(
                        description,
                        14,
                        false
                )
        );

        return header;
    }

    private VBox createCard() {

        VBox card = new VBox(14);

        card.setPadding(
                new Insets(20)
        );

        card.setStyle(
                "-fx-background-color: " + CARD + ";"
                        + "-fx-background-radius: 14;"
        );

        return card;
    }

    private VBox createStatCard(
            String title,
            String value,
            String color
    ) {

        VBox card = new VBox(10);

        card.setPadding(
                new Insets(20)
        );

        card.setMinWidth(150);

        card.setMaxWidth(Double.MAX_VALUE);

        HBox.setHgrow(
                card,
                Priority.ALWAYS
        );

        card.setStyle(
                "-fx-background-color: " + CARD + ";"
                        + "-fx-background-radius: 14;"
        );

        Label valueLabel = createLabel(
                value,
                30,
                true
        );

        valueLabel.setStyle(
                "-fx-text-fill: " + color + ";"
        );

        card.getChildren().addAll(
                createLabel(
                        title,
                        13,
                        false
                ),
                valueLabel
        );

        return card;
    }

    private VBox createEmptyCard(
            String message
    ) {

        VBox card = createCard();

        card.getChildren().add(
                createLabel(
                        message,
                        14,
                        false
                )
        );

        return card;
    }

    private VBox createErrorCard(
            String message
    ) {

        VBox card = createCard();

        Label error = createLabel(
                message,
                14,
                false
        );

        error.setStyle(
                "-fx-text-fill: " + RED + ";"
        );

        card.getChildren().add(error);

        return card;
    }

    private Label createLabel(
            String text,
            int fontSize,
            boolean bold
    ) {

        Label label = new Label(text);

        label.setWrapText(true);

        label.setStyle(
                "-fx-text-fill: " + TEXT + ";"
                        + "-fx-font-size: " + fontSize + "px;"
                        + (bold
                        ? "-fx-font-weight: bold;"
                        : "")
        );

        return label;
    }

    private Button createButton(
            String text,
            String color
    ) {

        Button button = new Button(text);

        button.setStyle(
                "-fx-background-color: " + color + ";"
                        + "-fx-text-fill: #0f172a;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 8;"
                        + "-fx-padding: 8 14 8 14;"
                        + "-fx-cursor: hand;"
        );

        return button;
    }

    private void setContent(
            VBox root
    ) {

        ScrollPane scrollPane = new ScrollPane(root);

        scrollPane.setFitToWidth(true);

        scrollPane.setStyle(
                "-fx-background: " + BACKGROUND + ";"
                        + "-fx-background-color: " + BACKGROUND + ";"
        );

        pageContainer.setCenter(scrollPane);
    }

    // =========================================================
    // ALERTS
    // =========================================================

    private void showAlert(
            Alert.AlertType type,
            String title,
            String message
    ) {

        Alert alert = new Alert(type);

        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);

        alert.showAndWait();
    }
}