package br.com.plataforma.controller;

import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Hyperlink;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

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

    @FXML
    public void initialize() {
        messageLabel.setText("");
    }

    @FXML
    private void handleLogin() {
        String email = usernameField.getText().trim();
        String password = passwordField.getText();

        if (email.isEmpty() || password.isEmpty()) {
            messageLabel.setText("Preencha todos os campos.");
            return;
        }

        if (!email.matches("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+$")) {
            messageLabel.setText("Informe um e-mail válido.");
            return;
        }

        messageLabel.setText("Campos preenchidos. Autenticação ainda não implementada.");
    }

    @FXML
    private void handleRequestAccess() {
        messageLabel.setText("Solicitação de acesso ainda não implementada.");
    }

    @FXML
    private void handleRecoverPassword() {
        messageLabel.setText("Recuperação de senha ainda não implementada.");
    }

    @FXML
    private void handleReportError() {
        messageLabel.setText("Relato de erros ainda não implementado.");
    }
}
