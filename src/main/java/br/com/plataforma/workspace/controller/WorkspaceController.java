package br.com.plataforma.workspace.controller;

import br.com.plataforma.employee.model.Role;
import br.com.plataforma.login.model.User;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class WorkspaceController {

    @FXML private Label welcomeLabel;
    @FXML private Label roleLabel;
    @FXML private VBox contentBox;
    @FXML private Button logoutButton;

    public void setUser(User user) {

        welcomeLabel.setText(
                "Bem-vindo, " + user.getEmployee().getName()
        );

        Role role = user.getEmployee().getRole();

        switch (role) {

            case FUNCIONARIO:
                roleLabel.setText("Área do Funcionário");
                showEmployeeContent();
                break;

            case GESTOR:
                roleLabel.setText("Área do Gestor");
                showManagerContent();
                break;

            case DIRETOR:
                roleLabel.setText("Área do Diretor");
                showDirectorContent();
                break;
        }
    }

    private void showEmployeeContent() {

        contentBox.getChildren().setAll(
                new Label("Suas atividades"),
                new Label("Solicitações"),
                new Label("Grupo de trabalho")
        );
    }

    private void showManagerContent() {

        contentBox.getChildren().setAll(
                new Label("Suas atividades"),
                new Label("Funcionários gerenciados"),
                new Label("Cadastro de trabalhos"),
                new Label("Acompanhamento da equipe")
        );
    }

    private void showDirectorContent() {

        contentBox.getChildren().setAll(
                new Label("Dashboard geral"),
                new Label("Relatórios gerenciais"),
                new Label("Avaliações"),
                new Label("Reuniões com gestores")
        );
    }

    @FXML
    private void handleLogout() {

        try {

            URL resource = getClass().getResource(
                    "/fxml/login/login.fxml"
            );

            if (resource == null) {
                throw new IOException(
                        "FXML de login não encontrado."
                );
            }

            FXMLLoader loader = new FXMLLoader(resource);

            Scene scene = new Scene(loader.load());

            Stage stage = (Stage) logoutButton
                    .getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle("Plataforma Corporativa");

        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
