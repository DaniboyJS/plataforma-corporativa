package br.com.plataforma.login.controller;

import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.service.AuthService;

import java.io.IOException;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class FirstAccessController {

    @FXML private TextField nameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML private PasswordField confirmPasswordField;
    @FXML private Button registerButton;
    @FXML private Label messageLabel;

    private AuthService authService;

    @FXML
    public void initialize() {
        authService = new AuthService(new UserRepository());
        messageLabel.setText("");
    }

    @FXML
    private void handleRegister() {

        String name = nameField.getText();
        String email = emailField.getText();
        String password = passwordField.getText();
        String confirmation = confirmPasswordField.getText();

        try {

            authService.firstAccess(
                    name,
                    email,
                    password,
                    confirmation
            );

            messageLabel.setText("Conta criada com sucesso!");

            nameField.clear();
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

            Stage stage = (Stage) registerButton.getScene().getWindow();

            stage.setScene(scene);
            stage.setTitle("Plataforma Corporativa");

        } catch (IOException e) {

            e.printStackTrace();
            messageLabel.setText("Erro ao retornar para o login.");
        }
    }
}
