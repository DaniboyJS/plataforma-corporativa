package br.com.plataforma.login.controller;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.service.AuthService;

import java.io.IOException;

import br.com.plataforma.employee.repository.EmployeeRepository;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class FirstAccessController {

    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button registerButton;
    @FXML private Label messageLabel;

    private AuthService authService;
    private ServiceContainer serviceContainer;

    public void setServiceContainer(ServiceContainer serviceContainer) {
        if (serviceContainer == null) {
            throw new IllegalArgumentException(
                    "ServiceContainer não pode ser nulo."
            );
        }
        this.serviceContainer = serviceContainer;
    }

    @FXML
    public void initialize() {
        authService = new AuthService(
                new UserRepository(),
                new EmployeeRepository()
        );

        messageLabel.setText("");
    }

    @FXML
    private void handleRegister() {

        String email = emailField.getText();
        String password = passwordField.getText();
        String confirmation = confirmPasswordField.getText();

        try {

            authService.firstAccess(
                    email,
                    password,
                    confirmation
            );

            messageLabel.setText("Conta criada com sucesso!");

            emailField.clear();
            passwordField.clear();
            confirmPasswordField.clear();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (RuntimeException e) {

            e.printStackTrace();
            messageLabel.setText(
                    "Erro ao realizar cadastro. Tente novamente."
            );
        }
    }

    @FXML
    private void handleBackToLogin() {

        try {

            FXMLLoader loader = new FXMLLoader(
                    getClass().getResource("/fxml/login/login.fxml")
            );

            Scene scene = new Scene(loader.load());

            LoginController loginController = loader.getController();
            loginController.setServiceContainer(serviceContainer);

            Stage stage = (Stage) registerButton.getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle("Plataforma Corporativa");

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();
            messageLabel.setText("Erro ao retornar para o login.");
        }
    }
}
