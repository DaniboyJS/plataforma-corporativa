package br.com.plataforma.workspace.director.controller;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.login.model.User;
import br.com.plataforma.team.model.Team;
import br.com.plataforma.work.model.Work;

import javafx.fxml.FXML;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;

import javafx.geometry.Insets;
import javafx.geometry.Pos;

import javafx.scene.Node;
import javafx.scene.control.Alert;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import javafx.scene.layout.BorderPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

public class DirectorWorkspaceController {

    private final DateTimeFormatter dateFormatter =
            DateTimeFormatter.ofPattern("dd/MM/yyyy");

    @FXML
    private BorderPane pageContainer;

    private ServiceContainer serviceContainer;
    private User user;

    // =========================================================
    // DEPENDENCY INJECTION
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
            throw new IllegalArgumentException(
                    "Usuário inválido para o workspace do diretor."
            );
        }

        this.user = user;
        showDashboard();
    }

    // =========================================================
    // DASHBOARD
    // =========================================================

    public void showDashboard() {

        if (!validateServices()) {
            return;
        }

        try {

            Overview overview = loadOverview();

            Label title = createTitle(
                    "Olá, " + user.getEmployee().getName()
            );

            Label subtitle = createSubtitle(
                    "Visão geral da empresa e acompanhamento dos trabalhos."
            );

            HBox metrics = new HBox(
                    14,
                    createMetricCard(
                            "Funcionários",
                            String.valueOf(overview.employees().size()),
                            "Pessoas cadastradas"
                    ),
                    createMetricCard(
                            "Equipes",
                            String.valueOf(overview.teams().size()),
                            "Equipes da empresa"
                    ),
                    createMetricCard(
                            "Trabalhos",
                            String.valueOf(overview.works().size()),
                            "Trabalhos registrados"
                    ),
                    createMetricCard(
                            "Em andamento",
                            String.valueOf(countWorks(
                                    overview.works(),
                                    Work.Status.EM_ANDAMENTO
                            )),
                            "Trabalhos ativos"
                    )
            );

            for (Node node : metrics.getChildren()) {
                HBox.setHgrow(node, Priority.ALWAYS);
            }

            Label worksTitle = createSectionTitle(
                    "Acompanhamento dos trabalhos"
            );

            List<Work> latestWorks =
                    new ArrayList<>(overview.works());

            latestWorks.sort(
                    Comparator.comparingInt(Work::getId).reversed()
            );

            if (latestWorks.size() > 6) {
                latestWorks = latestWorks.subList(0, 6);
            }

            TableView<Work> worksTable = createWorksTable(
                    FXCollections.observableArrayList(latestWorks),
                    overview.teamNames(),
                    overview.progressByWorkId()
            );

            VBox page = createPage(
                    title,
                    subtitle,
                    metrics,
                    worksTitle,
                    worksTable
            );

            VBox.setVgrow(worksTable, Priority.ALWAYS);

            pageContainer.setCenter(page);

        } catch (Exception e) {

            showError(
                    "Erro ao carregar o dashboard",
                    e
            );
        }
    }

    // =========================================================
    // WORKS
    // =========================================================

    public void showWorks() {

        if (!validateServices()) {
            return;
        }

        try {

            Overview overview = loadOverview();

            Label title = createTitle("Trabalhos");

            Label subtitle = createSubtitle(
                    "Consulte todos os trabalhos cadastrados na empresa."
            );

            TextField searchField = new TextField();

            searchField.setPromptText(
                    "Buscar por título, descrição, equipe ou ID..."
            );

            searchField.getStyleClass().add("search-field");

            ObservableList<Work> works =
                    FXCollections.observableArrayList(
                            overview.works()
                    );

            FilteredList<Work> filteredWorks =
                    new FilteredList<>(works, work -> true);

            TableView<Work> worksTable = createWorksTable(
                    filteredWorks,
                    overview.teamNames(),
                    overview.progressByWorkId()
            );

            Label resultLabel = createSubtitle(
                    filteredWorks.size() + " trabalhos encontrados"
            );

            searchField.textProperty().addListener(
                    (observable, oldValue, newValue) -> {

                        String search = normalize(newValue);

                        filteredWorks.setPredicate(work -> {

                            if (search.isEmpty()) {
                                return true;
                            }

                            String titleText =
                                    normalize(work.getTitle());

                            String description =
                                    normalize(work.getDescription());

                            String teamName = normalize(
                                    overview.teamNames().getOrDefault(
                                            work.getTeamId(),
                                            ""
                                    )
                            );

                            String id = String.valueOf(work.getId());

                            return titleText.contains(search)
                                    || description.contains(search)
                                    || teamName.contains(search)
                                    || id.contains(search);
                        });

                        resultLabel.setText(
                                filteredWorks.size()
                                        + " trabalhos encontrados"
                        );
                    }
            );

            VBox page = createPage(
                    title,
                    subtitle,
                    searchField,
                    resultLabel,
                    worksTable
            );

            VBox.setVgrow(worksTable, Priority.ALWAYS);

            pageContainer.setCenter(page);

        } catch (Exception e) {

            showError(
                    "Erro ao carregar os trabalhos",
                    e
            );
        }
    }

    // =========================================================
    // REPORTS
    // =========================================================

    public void showReports() {

        if (!validateServices()) {
            return;
        }

        try {

            Overview overview = loadOverview();

            List<Work> works = overview.works();

            Label title = createTitle("Relatórios");

            Label subtitle = createSubtitle(
                    "Indicadores consolidados de desempenho da empresa."
            );

            HBox statusMetrics = new HBox(
                    14,
                    createMetricCard(
                            "Planejados",
                            String.valueOf(countWorks(
                                    works,
                                    Work.Status.PLANEJADO
                            )),
                            "Aguardando início"
                    ),
                    createMetricCard(
                            "Em andamento",
                            String.valueOf(countWorks(
                                    works,
                                    Work.Status.EM_ANDAMENTO
                            )),
                            "Em execução"
                    ),
                    createMetricCard(
                            "Concluídos",
                            String.valueOf(countWorks(
                                    works,
                                    Work.Status.CONCLUIDO
                            )),
                            "Finalizados"
                    ),
                    createMetricCard(
                            "Cancelados",
                            String.valueOf(countWorks(
                                    works,
                                    Work.Status.CANCELADO
                            )),
                            "Encerrados"
                    )
            );

            for (Node node : statusMetrics.getChildren()) {
                HBox.setHgrow(node, Priority.ALWAYS);
            }

            double averageProgress = 0.0;

            if (!works.isEmpty()) {

                averageProgress = overview.progressByWorkId()
                        .values()
                        .stream()
                        .mapToDouble(Double::doubleValue)
                        .average()
                        .orElse(0.0);
            }

            Label progressTitle = createSectionTitle(
                    "Progresso médio dos trabalhos"
            );

            ProgressBar progressBar = new ProgressBar(
                    averageProgress / 100.0
            );

            progressBar.setMaxWidth(Double.MAX_VALUE);

            Label progressValue = createSubtitle(
                    String.format(
                            Locale.forLanguageTag("pt-BR"),
                            "%.0f%% de progresso médio",
                            averageProgress
                    )
            );

            VBox progressPanel = new VBox(
                    10,
                    progressTitle,
                    progressBar,
                    progressValue
            );

            progressPanel.getStyleClass().add("team-details");

            Label teamsTitle = createSectionTitle(
                    "Desempenho por equipe"
            );

            TableView<TeamReport> teamsTable =
                    createTeamReportTable(
                            buildTeamReports(overview)
                    );

            VBox page = createPage(
                    title,
                    subtitle,
                    statusMetrics,
                    progressPanel,
                    teamsTitle,
                    teamsTable
            );

            VBox.setVgrow(teamsTable, Priority.ALWAYS);

            pageContainer.setCenter(page);

        } catch (Exception e) {

            showError(
                    "Erro ao gerar relatórios",
                    e
            );
        }
    }

    // =========================================================
    // EVALUATIONS AND MEETINGS
    // =========================================================

    public void showEvaluations() {

        showPendingModule(
                "Avaliações",
                "O backend atual ainda não possui um modelo persistente "
                        + "de avaliações de funcionários."
        );
    }

    public void showMeetings() {

        showPendingModule(
                "Reuniões",
                "O backend atual ainda não possui um modelo persistente "
                        + "para organização de reuniões."
        );
    }

    private void showPendingModule(
            String titleText,
            String descriptionText
    ) {

        Label title = createTitle(titleText);

        Label subtitle = createSubtitle(descriptionText);

        Label information = createSubtitle(
                "Este módulo será conectado ao banco de dados quando "
                        + "sua estrutura de informações estiver definida."
        );

        VBox informationPanel = new VBox(
                12,
                information
        );

        informationPanel.getStyleClass().add("team-details");

        pageContainer.setCenter(
                createPage(
                        title,
                        subtitle,
                        informationPanel
                )
        );
    }

    // =========================================================
    // DATA LOADING
    // =========================================================

    private Overview loadOverview() throws Exception {

        List<Employee> employees =
                serviceContainer.getEmployeeService()
                        .findAllEmployees();

        List<Team> teams =
                serviceContainer.getTeamService()
                        .findAllTeams();

        List<Work> works =
                serviceContainer.getWorkService()
                        .findAllWorks();

        List<br.com.plataforma.activity.model.Activity> activities =
                serviceContainer.getActivityService()
                        .findAllActivities();

        Map<Integer, String> teamNames = new HashMap<>();

        for (Team team : teams) {
            teamNames.put(
                    team.getId(),
                    team.getName()
            );
        }

        Map<Integer, Double> progressByWorkId =
                new HashMap<>();

        for (Work work : works) {

            progressByWorkId.put(
                    work.getId(),
                    serviceContainer.getWorkService()
                            .calculateProgress(work.getId())
            );
        }

        return new Overview(
                employees,
                teams,
                works,
                activities.size(),
                teamNames,
                progressByWorkId
        );
    }

    private List<TeamReport> buildTeamReports(
            Overview overview
    ) {

        Map<Integer, Employee> employeesById =
                new HashMap<>();

        for (Employee employee : overview.employees()) {
            employeesById.put(
                    employee.getId(),
                    employee
            );
        }

        List<TeamReport> reports = new ArrayList<>();

        for (Team team : overview.teams()) {

            Employee manager = employeesById.get(
                    team.getManagerEmployeeId()
            );

            String managerName = manager == null
                    ? "Não identificado"
                    : manager.getName();

            List<Work> teamWorks = overview.works()
                    .stream()
                    .filter(work ->
                            work.getTeamId() == team.getId()
                    )
                    .toList();

            double averageProgress = teamWorks.stream()
                    .mapToDouble(work ->
                            overview.progressByWorkId()
                                    .getOrDefault(work.getId(), 0.0)
                    )
                    .average()
                    .orElse(0.0);

            reports.add(
                    new TeamReport(
                            team.getName(),
                            managerName,
                            teamWorks.size(),
                            averageProgress
                    )
            );
        }

        return reports;
    }

    // =========================================================
    // TABLES
    // =========================================================

    private TableView<Work> createWorksTable(
            ObservableList<Work> works,
            Map<Integer, String> teamNames,
            Map<Integer, Double> progressByWorkId
    ) {

        TableView<Work> table = new TableView<>();

        table.getStyleClass().add("employee-table");

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        table.setPlaceholder(
                new Label("Nenhum trabalho encontrado.")
        );

        TableColumn<Work, String> idColumn =
                new TableColumn<>("ID");

        idColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        "#" + cell.getValue().getId()
                )
        );

        TableColumn<Work, String> titleColumn =
                new TableColumn<>("Trabalho");

        titleColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().getTitle()
                )
        );

        TableColumn<Work, String> teamColumn =
                new TableColumn<>("Equipe");

        teamColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        teamNames.getOrDefault(
                                cell.getValue().getTeamId(),
                                "Equipe não identificada"
                        )
                )
        );

        TableColumn<Work, String> deadlineColumn =
                new TableColumn<>("Prazo");

        deadlineColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        formatDate(cell.getValue().getDeadline())
                )
        );

        TableColumn<Work, String> statusColumn =
                new TableColumn<>("Status");

        statusColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        formatWorkStatus(
                                cell.getValue().getStatus()
                        )
                )
        );

        TableColumn<Work, String> progressColumn =
                new TableColumn<>("Progresso");

        progressColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        String.format(
                                Locale.forLanguageTag("pt-BR"),
                                "%.0f%%",
                                progressByWorkId.getOrDefault(
                                        cell.getValue().getId(),
                                        0.0
                                )
                        )
                )
        );

        table.getColumns().addAll(
                idColumn,
                titleColumn,
                teamColumn,
                deadlineColumn,
                statusColumn,
                progressColumn
        );

        table.setItems(works);

        return table;
    }

    private TableView<TeamReport> createTeamReportTable(
            List<TeamReport> reports
    ) {

        TableView<TeamReport> table = new TableView<>();

        table.getStyleClass().add("employee-table");

        table.setColumnResizePolicy(
                TableView.CONSTRAINED_RESIZE_POLICY
        );

        table.setPlaceholder(
                new Label("Nenhuma equipe cadastrada.")
        );

        TableColumn<TeamReport, String> teamColumn =
                new TableColumn<>("Equipe");

        teamColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().teamName()
                )
        );

        TableColumn<TeamReport, String> managerColumn =
                new TableColumn<>("Gestor");

        managerColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        cell.getValue().managerName()
                )
        );

        TableColumn<TeamReport, String> worksColumn =
                new TableColumn<>("Trabalhos");

        worksColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        String.valueOf(
                                cell.getValue().workCount()
                        )
                )
        );

        TableColumn<TeamReport, String> progressColumn =
                new TableColumn<>("Progresso médio");

        progressColumn.setCellValueFactory(cell ->
                new ReadOnlyStringWrapper(
                        String.format(
                                Locale.forLanguageTag("pt-BR"),
                                "%.0f%%",
                                cell.getValue().averageProgress()
                        )
                )
        );

        table.getColumns().addAll(
                teamColumn,
                managerColumn,
                worksColumn,
                progressColumn
        );

        table.setItems(
                FXCollections.observableArrayList(reports)
        );

        return table;
    }

    // =========================================================
    // COMPONENTS
    // =========================================================

    private VBox createPage(
            Node... content
    ) {

        VBox page = new VBox(
                16,
                content
        );

        page.getStyleClass().add("page-container");

        page.setPadding(
                new Insets(24)
        );

        VBox.setVgrow(
                page,
                Priority.ALWAYS
        );

        return page;
    }

    private VBox createMetricCard(
            String title,
            String value,
            String description
    ) {

        Label titleLabel = new Label(title);

        titleLabel.setStyle(
                "-fx-text-fill: #AFC0D4;"
                        + "-fx-font-size: 12px;"
                        + "-fx-font-weight: bold;"
        );

        Label valueLabel = new Label(value);

        valueLabel.setStyle(
                "-fx-text-fill: #F8FAFC;"
                        + "-fx-font-size: 26px;"
                        + "-fx-font-weight: bold;"
        );

        Label descriptionLabel = new Label(description);

        descriptionLabel.setStyle(
                "-fx-text-fill: #94A3B8;"
                        + "-fx-font-size: 11px;"
        );

        VBox card = new VBox(
                8,
                titleLabel,
                valueLabel,
                descriptionLabel
        );

        card.setPadding(
                new Insets(17)
        );

        card.setMinWidth(135);

        card.setStyle(
                "-fx-background-color: #111C2E;"
                        + "-fx-border-color: #263449;"
                        + "-fx-border-radius: 9px;"
                        + "-fx-background-radius: 9px;"
        );

        return card;
    }

    private Label createTitle(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("page-title");

        return label;
    }

    private Label createSubtitle(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("page-subtitle");

        label.setWrapText(true);

        return label;
    }

    private Label createSectionTitle(String text) {

        Label label = new Label(text);

        label.getStyleClass().add("section-title");

        return label;
    }

    // =========================================================
    // HELPERS
    // =========================================================

    private boolean validateServices() {

        if (serviceContainer == null) {

            showError(
                    "Serviços indisponíveis",
                    new IllegalStateException(
                            "O ServiceContainer não foi configurado."
                    )
            );

            return false;
        }

        return true;
    }

    private long countWorks(
            List<Work> works,
            Work.Status status
    ) {

        return works.stream()
                .filter(work -> work.getStatus() == status)
                .count();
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

    private String formatDate(LocalDate date) {

        return date == null
                ? "Não definido"
                : date.format(dateFormatter);
    }

    private String normalize(String value) {

        if (value == null) {
            return "";
        }

        return value.trim().toLowerCase(Locale.ROOT);
    }

    private void showError(
            String title,
            Exception exception
    ) {

        Alert alert = new Alert(
                Alert.AlertType.ERROR
        );

        alert.setTitle(title);
        alert.setHeaderText(title);

        String message = exception.getMessage();

        alert.setContentText(
                message == null || message.isBlank()
                        ? "Ocorreu um erro inesperado."
                        : message
        );

        alert.showAndWait();
    }

    // =========================================================
    // DATA STRUCTURES
    // =========================================================

    private record Overview(
            List<Employee> employees,
            List<Team> teams,
            List<Work> works,
            int activityCount,
            Map<Integer, String> teamNames,
            Map<Integer, Double> progressByWorkId
    ) {
    }

    private record TeamReport(
            String teamName,
            String managerName,
            int workCount,
            double averageProgress
    ) {
    }
}
