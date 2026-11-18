package br.com.plataforma.login.controller;

import br.com.plataforma.database.Database;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.login.model.User;
import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.service.AuthService;
import br.com.plataforma.session.Session;
import br.com.plataforma.workspace.controller.WorkspaceController;

import java.io.IOException;
import java.net.URL;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class LoginController {

    @FXML
    private TextField usernameField;

    @FXML
    private PasswordField passwordField;

    @FXML
    private Button loginButton;

    @FXML
    private Label messageLabel;

    @FXML
    private Hyperlink requestAccessLink;

    @FXML
    private Hyperlink recoverPasswordLink;

    @FXML
    private Hyperlink reportErrorLink;

    private AuthService authService;

    @FXML
    public void initialize() {

        messageLabel.setText("");

        Database.initialize();

        UserRepository userRepository = new UserRepository();
        EmployeeRepository employeeRepository = new EmployeeRepository();

        authService = new AuthService(
                userRepository,
                employeeRepository
        );
    }

    private FXMLLoader createLoader(String resourcePath)
            throws IOException {

        URL resource = getClass().getResource(resourcePath);

        if (resource == null) {
            throw new IOException(
                    "FXML não encontrado: " + resourcePath
            );
        }

        return new FXMLLoader(resource);
    }

    @FXML
    private void handleLogin() {

        String email = usernameField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Preencha todos os campos.");
            return;
        }

        try {

            User user = authService.authenticate(email, password);

            if (user == null) {
                messageLabel.setText("E-mail ou senha incorretos.");
                return;
            }

            FXMLLoader loader = createLoader(
                    "/fxml/workspace/workspace.fxml"
            );

            Scene scene = new Scene(loader.load());

            Session.start(user);

            WorkspaceController controller = loader.getController();
            controller.setUser(user);

            Stage stage = (Stage) loginButton.getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle("Plataforma Corporativa");
            stage.setMaximized(true);

        } catch (IOException | RuntimeException e) {

            Session.end();

            e.printStackTrace();

            messageLabel.setText(
                    "Erro ao abrir o ambiente de trabalho."
            );
        }
    }

    @FXML
    private void handleRequestAccess() {

        try {

            FXMLLoader loader = createLoader(
                    "/fxml/login/first-access.fxml"
            );

            Scene scene = new Scene(loader.load());

            Stage stage = (Stage) requestAccessLink.getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle(
                    "Primeiro Acesso - Plataforma Corporativa"
            );

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Erro ao abrir a tela de primeiro acesso."
            );
        }
    }

    @FXML
    private void handleRecoverPassword() {

        try {

            FXMLLoader loader = createLoader(
                    "/fxml/login/password-reset.fxml"
            );

            Scene scene = new Scene(loader.load());

            Stage stage = (Stage) recoverPasswordLink.getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle(
                    "Recuperação de Senha - Plataforma Corporativa"
            );

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Erro ao abrir a tela de recuperação de senha."
            );
        }
    }

    @FXML
    private void handleReportError() {

        try {

            FXMLLoader loader = createLoader(
                    "/fxml/errorreport/error-report.fxml"
            );

            Scene scene = new Scene(loader.load());

            Stage stage = (Stage) reportErrorLink.getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle(
                    "Relatar um erro - Plataforma Corporativa"
            );

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Erro ao abrir a tela de relato de erros."
            );
        }
    }
}
