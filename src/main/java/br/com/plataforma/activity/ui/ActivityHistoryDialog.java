package br.com.plataforma.activity.ui;

import br.com.plataforma.activity.model.Activity;
import br.com.plataforma.activity.model.ActivityUpdate;
import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.model.Employee;
import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;
import javafx.stage.Window;

import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Histórico compartilhado das atividades, utilizado pelos workspaces
 * do gestor e do funcionário.
 */
public final class ActivityHistoryDialog {

    private static final String BACKGROUND = "#0B1220";
    private static final String PANEL = "#111C2D";
    private static final String PANEL_LIGHT = "#17263A";
    private static final String BORDER = "#26384F";
    private static final String TEXT = "#F1F5F9";
    private static final String MUTED = "#94A8BE";
    private static final String CYAN = "#0891B2";
    private static final String GREEN = "#22C55E";
    private static final String AMBER = "#F59E0B";

    private static final DateTimeFormatter DATE_TIME_FORMAT =
            DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    private ActivityHistoryDialog() {
    }

    public static void show(
            Window owner,
            Activity activity,
            User user,
            ServiceContainer services
    ) {
        if (activity == null || user == null || user.getEmployee() == null
                || services == null) {
            throw new IllegalArgumentException(
                    "Não foi possível abrir o histórico da atividade."
            );
        }

        Stage stage = new Stage();
        stage.setTitle("Histórico da atividade");
        stage.setMinWidth(680);
        stage.setMinHeight(600);
        stage.setWidth(820);
        stage.setHeight(720);
        stage.setResizable(true);

        if (owner != null) {
            stage.initOwner(owner);
            stage.initModality(Modality.WINDOW_MODAL);
        } else {
            stage.initModality(Modality.APPLICATION_MODAL);
        }

        VBox root = new VBox(16);
        root.setPadding(new Insets(24));
        root.setStyle(
                "-fx-background-color: " + BACKGROUND + ";"
                        + "-fx-border-color: " + BORDER + ";"
        );

        Label heading = new Label(activity.getTitle());
        heading.setWrapText(true);
        heading.setStyle(
                "-fx-text-fill: " + TEXT + ";"
                        + "-fx-font-size: 21px;"
                        + "-fx-font-weight: bold;"
        );

        Label subheading = new Label(
                "Atividade #" + activity.getId()
                        + "  •  Trabalho #" + activity.getWorkId()
                        + "  •  " + formatStatus(activity.getStatus())
        );
        subheading.setStyle(
                "-fx-text-fill: " + MUTED + ";"
                        + "-fx-font-size: 12px;"
        );

        VBox headingBox = new VBox(6, heading, subheading);

        Label historyTitle = new Label("Histórico de atualizações");
        historyTitle.setStyle(
                "-fx-text-fill: " + TEXT + ";"
                        + "-fx-font-size: 15px;"
                        + "-fx-font-weight: bold;"
        );

        Label historySubtitle = new Label(
                "Registros publicados pela equipe e alterações de status."
        );
        historySubtitle.setStyle(
                "-fx-text-fill: " + MUTED + ";"
                        + "-fx-font-size: 11px;"
        );

        VBox historyContent = new VBox(12);
        historyContent.setPadding(new Insets(14));

        ScrollPane historyScroll = new ScrollPane(historyContent);
        historyScroll.setFitToWidth(true);
        historyScroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        historyScroll.setStyle(
                "-fx-background: " + BACKGROUND + ";"
                        + "-fx-background-color: " + BACKGROUND + ";"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 9px;"
                        + "-fx-background-radius: 9px;"
        );
        VBox.setVgrow(historyScroll, Priority.ALWAYS);

        Label newUpdateTitle = new Label("Publicar atualização");
        newUpdateTitle.setStyle(
                "-fx-text-fill: " + TEXT + ";"
                        + "-fx-font-size: 15px;"
                        + "-fx-font-weight: bold;"
        );

        TextField titleField = new TextField();
        titleField.setPromptText("Título curto, como uma mensagem de commit");
        styleTextField(titleField);

        TextArea descriptionArea = new TextArea();
        descriptionArea.setPromptText(
                "Descreva o que foi feito, os resultados, decisões ou dificuldades..."
        );
        descriptionArea.setWrapText(true);
        descriptionArea.setPrefRowCount(3);
        descriptionArea.setMaxHeight(105);
        styleTextArea(descriptionArea);

        Label feedbackLabel = new Label(" ");
        feedbackLabel.setWrapText(true);
        feedbackLabel.setStyle(
                "-fx-text-fill: #FCA5A5;"
                        + "-fx-font-size: 11px;"
        );

        Button closeButton = createButton("Fechar", false);
        Button publishButton = createButton("Publicar atualização", true);

        HBox actions = new HBox(10, closeButton, publishButton);
        actions.setAlignment(Pos.CENTER_RIGHT);

        boolean canPublish = activity.getStatus() != Activity.Status.CANCELADA
                && activity.getStatus() != Activity.Status.CONCLUIDA;
        titleField.setDisable(!canPublish);
        descriptionArea.setDisable(!canPublish);
        publishButton.setDisable(!canPublish);

        if (!canPublish) {
            feedbackLabel.setText(
                    activity.getStatus() == Activity.Status.CONCLUIDA
                            ? "Atividade concluída: histórico disponível somente para consulta."
                            : "Atividade cancelada: histórico disponível somente para consulta."
            );
        }

        Runnable loadHistory = () -> loadHistory(
                activity,
                user,
                services,
                historyContent
        );

        loadHistory.run();

        publishButton.setOnAction(event -> {
            String title = titleField.getText() == null
                    ? ""
                    : titleField.getText().trim();
            String description = descriptionArea.getText() == null
                    ? ""
                    : descriptionArea.getText().trim();

            if (title.isBlank()) {
                feedbackLabel.setText("Informe um título para a atualização.");
                titleField.requestFocus();
                return;
            }

            if (title.length() > 120) {
                feedbackLabel.setText(
                        "O título deve ter no máximo 120 caracteres."
                );
                titleField.requestFocus();
                return;
            }

            if (description.isBlank()) {
                feedbackLabel.setText("Descreva a atualização antes de publicar.");
                descriptionArea.requestFocus();
                return;
            }

            if (description.length() > 4000) {
                feedbackLabel.setText(
                        "A descrição deve ter no máximo 4.000 caracteres."
                );
                descriptionArea.requestFocus();
                return;
            }

            publishButton.setDisable(true);
            feedbackLabel.setText("Publicando atualização...");
            feedbackLabel.setStyle(
                    "-fx-text-fill: " + MUTED + "; -fx-font-size: 11px;"
            );

            try {
                int employeeId = user.getEmployee().getId();

                if (user.getRole() == Role.GESTOR) {
                    services.getActivityService().publishUpdateByManager(
                            activity.getId(),
                            employeeId,
                            title,
                            description
                    );
                } else {
                    services.getActivityService().publishUpdateByEmployee(
                            activity.getId(),
                            employeeId,
                            title,
                            description
                    );
                }

                titleField.clear();
                descriptionArea.clear();
                feedbackLabel.setText("Atualização publicada com sucesso.");
                feedbackLabel.setStyle(
                        "-fx-text-fill: " + GREEN + "; -fx-font-size: 11px;"
                );
                loadHistory.run();

            } catch (Exception e) {
                feedbackLabel.setText(
                        e.getMessage() == null
                                ? "Não foi possível publicar a atualização."
                                : e.getMessage()
                );
                feedbackLabel.setStyle(
                        "-fx-text-fill: #FCA5A5; -fx-font-size: 11px;"
                );
            } finally {
                publishButton.setDisable(!canPublish);
            }
        });

        closeButton.setOnAction(event -> stage.close());

        VBox composeBox = new VBox(
                9,
                newUpdateTitle,
                titleField,
                descriptionArea,
                feedbackLabel,
                actions
        );
        composeBox.setPadding(new Insets(15));
        composeBox.setStyle(
                "-fx-background-color: " + PANEL + ";"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 10px;"
                        + "-fx-background-radius: 10px;"
        );

        root.getChildren().addAll(
                headingBox,
                new VBox(4, historyTitle, historySubtitle),
                historyScroll,
                composeBox
        );

        stage.setScene(new Scene(root));
        stage.showAndWait();
    }

    private static void loadHistory(
            Activity activity,
            User user,
            ServiceContainer services,
            VBox container
    ) {
        container.getChildren().clear();

        try {
            int employeeId = user.getEmployee().getId();
            List<ActivityUpdate> updates;

            if (user.getRole() == Role.GESTOR) {
                updates = services.getActivityService()
                        .findUpdatesByManager(activity.getId(), employeeId);
            } else {
                updates = services.getActivityService()
                        .findUpdatesByEmployee(activity.getId(), employeeId);
            }

            if (updates.isEmpty()) {
                Label empty = new Label(
                        "Nenhuma atualização registrada ainda.\n"
                                + "A primeira publicação pode documentar o início do trabalho."
                );
                empty.setWrapText(true);
                empty.setStyle(
                        "-fx-text-fill: " + MUTED + ";"
                                + "-fx-font-size: 12px;"
                                + "-fx-padding: 18px;"
                );
                container.getChildren().add(empty);
                return;
            }

            Map<Integer, String> authorNames = new HashMap<>();

            for (ActivityUpdate update : updates) {
                String authorName = authorNames.computeIfAbsent(
                        update.getEmployeeId(),
                        id -> {
                            try {
                                Employee employee = services.getEmployeeService()
                                        .findEmployeeById(id);
                                return employee.getName();
                            } catch (Exception ignored) {
                                return "Funcionário #" + id;
                            }
                        }
                );

                container.getChildren().add(
                        createUpdateCard(update, authorName)
                );
            }

        } catch (Exception e) {
            Label error = new Label(
                    e.getMessage() == null
                            ? "Não foi possível carregar o histórico."
                            : e.getMessage()
            );
            error.setWrapText(true);
            error.setStyle(
                    "-fx-text-fill: #FCA5A5; -fx-font-size: 12px;"
            );
            container.getChildren().add(error);
        }
    }

    private static VBox createUpdateCard(
            ActivityUpdate update,
            String authorName
    ) {
        boolean statusEvent = update.getType() == ActivityUpdate.Type.STATUS;
        String accent = statusEvent ? AMBER : CYAN;

        Label kind = new Label(
                statusEvent ? "ALTERAÇÃO DE STATUS" : "ATUALIZAÇÃO"
        );
        kind.setStyle(
                "-fx-text-fill: " + accent + ";"
                        + "-fx-font-size: 9px;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-color: " + accent + "22;"
                        + "-fx-background-radius: 20px;"
                        + "-fx-padding: 4px 8px;"
        );

        Label title = new Label(update.getTitle());
        title.setWrapText(true);
        title.setStyle(
                "-fx-text-fill: " + TEXT + ";"
                        + "-fx-font-size: 13px;"
                        + "-fx-font-weight: bold;"
        );

        Label description = new Label(update.getDescription());
        description.setWrapText(true);
        description.setStyle(
                "-fx-text-fill: #CBD5E1;"
                        + "-fx-font-size: 12px;"
        );

        String timestamp = update.getCreatedAt() == null
                ? "Data não disponível"
                : update.getCreatedAt().format(DATE_TIME_FORMAT);

        Label meta = new Label(authorName + "  •  " + timestamp);
        meta.setStyle(
                "-fx-text-fill: " + MUTED + ";"
                        + "-fx-font-size: 10px;"
        );

        VBox card = new VBox(8, kind, title, description, meta);
        card.setPadding(new Insets(13));
        card.setStyle(
                "-fx-background-color: " + PANEL_LIGHT + ";"
                        + "-fx-border-color: " + BORDER + ";"
                        + "-fx-border-radius: 8px;"
                        + "-fx-background-radius: 8px;"
        );

        return card;
    }

    private static void styleTextField(TextField field) {
        field.setMaxWidth(Double.MAX_VALUE);
        field.setStyle(
                "-fx-background-color: #1E293B;"
                        + "-fx-text-fill: " + TEXT + ";"
                        + "-fx-prompt-text-fill: " + MUTED + ";"
                        + "-fx-highlight-fill: #0E7490;"
                        + "-fx-highlight-text-fill: white;"
                        + "-fx-border-color: #3B4D63;"
                        + "-fx-border-radius: 7px;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 10px 12px;"
                        + "-fx-font-size: 12px;"
        );
    }

    private static void styleTextArea(TextArea area) {
        area.setMaxWidth(Double.MAX_VALUE);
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

    private static Button createButton(String text, boolean primary) {
        Button button = new Button(text);
        button.setMinWidth(110);
        button.setPrefHeight(38);
        button.setStyle(primary
                ? "-fx-background-color: " + CYAN + ";"
                        + "-fx-text-fill: white;"
                        + "-fx-font-weight: bold;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 16px;"
                        + "-fx-cursor: hand;"
                : "-fx-background-color: #263449;"
                        + "-fx-text-fill: #E2E8F0;"
                        + "-fx-background-radius: 7px;"
                        + "-fx-padding: 9px 16px;"
                        + "-fx-cursor: hand;");
        return button;
    }

    private static String formatStatus(Activity.Status status) {
        return switch (status) {
            case PENDENTE -> "Pendente";
            case EM_ANDAMENTO -> "Em andamento";
            case CONCLUIDA -> "Concluída";
            case CANCELADA -> "Cancelada";
        };
    }
}
