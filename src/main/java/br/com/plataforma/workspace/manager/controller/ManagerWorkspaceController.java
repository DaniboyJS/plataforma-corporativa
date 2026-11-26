package br.com.plataforma.workspace.manager.controller;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.login.model.User;

import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;

public class ManagerWorkspaceController {

    @FXML
    private BorderPane pageContainer;

    private ServiceContainer serviceContainer;
    private User user;

    public void setServiceContainer(ServiceContainer serviceContainer) {
        this.serviceContainer = serviceContainer;
    }

    public void setUser(User user) {
        this.user = user;
        showWelcome();
    }

    @FXML
    public void initialize() {
    }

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

    public void showEmployees() {
        showPage(
                "Funcionários",
                "Consulte e gerencie os funcionários sob sua responsabilidade."
        );
    }

    public void showTeams() {
        showPage(
                "Equipes",
                "Crie equipes e gerencie seus integrantes."
        );
    }

    public void showWorks() {
        showPage(
                "Trabalhos",
                "Crie trabalhos, cadastre atividades e acompanhe seu andamento."
        );
    }

    private void showPage(String title, String description) {

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("page-title");

        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("page-subtitle");

        VBox page = new VBox(12);
        page.getStyleClass().add("page-container");

        page.getChildren().addAll(
                titleLabel,
                descriptionLabel
        );

        pageContainer.setCenter(page);
    }
}
