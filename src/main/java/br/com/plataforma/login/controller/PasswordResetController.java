package br.com.plataforma.login.controller;

import java.io.IOException;

import br.com.plataforma.config.ServiceContainer;
import java.net.URL;

import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.service.PasswordResetService;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

public class PasswordResetController {

    @FXML
    private TextField emailField;

    @FXML
    private TextField codeField;

    @FXML
    private PasswordField newPasswordField;

    @FXML
    private PasswordField confirmPasswordField;

    @FXML
    private Label messageLabel;

    private PasswordResetService passwordResetService;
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
    private void initialize() {
        messageLabel.setText("");

        UserRepository userRepository = new UserRepository();
        passwordResetService = new PasswordResetService(userRepository);
    }

    @FXML
    private void handleRequestCode() {

        String email = emailField.getText();

        if (email == null || email.isBlank()) {
            messageLabel.setText("Informe seu e-mail corporativo.");
            return;
        }

        String code = passwordResetService.requestCode(email);

        if (code == null) {
            messageLabel.setText(
                    "Se o e-mail estiver cadastrado, você receberá um código."
            );
            return;
        }

        messageLabel.setText(
                "Código gerado! (Simulação de envio)\n"
                + "Código para desenvolvimento: " + code
        );
    }

    @FXML
    private void handleResetPassword() {

        String email = emailField.getText();
        String code = codeField.getText();
        String newPassword = newPasswordField.getText();
        String confirmation = confirmPasswordField.getText();

        if (email == null || email.isBlank()
                || code == null || code.isBlank()
                || newPassword == null || newPassword.isBlank()
                || confirmation == null || confirmation.isBlank()) {

            messageLabel.setText("Preencha todos os campos.");
            return;
        }

        if (!passwordResetService.verifyCode(email, code)) {
            messageLabel.setText(
                    "Código inválido, expirado ou já utilizado."
            );
            return;
        }

        if (newPassword.length() < 8) {
            messageLabel.setText(
                    "A senha deve possuir pelo menos 8 caracteres."
            );
            return;
        }

        if (!newPassword.equals(confirmation)) {
            messageLabel.setText("As senhas não coincidem.");
            return;
        }

        boolean updated = passwordResetService.resetPassword(
                email,
                newPassword,
                confirmation
        );

        if (!updated) {
            messageLabel.setText(
                    "Não foi possível redefinir a senha."
            );
            return;
        }

        messageLabel.setText(
                "Senha redefinida com sucesso! Você já pode voltar ao login."
        );

        codeField.clear();
        newPasswordField.clear();
        confirmPasswordField.clear();
    }

    @FXML
    private void handleBackToLogin() {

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

            LoginController loginController = loader.getController();
            loginController.setServiceContainer(serviceContainer);

            Stage stage = (Stage) emailField
                    .getScene()
                    .getWindow();

            stage.setScene(scene);
            stage.setTitle("Plataforma Corporativa");

        } catch (IOException | RuntimeException e) {
            e.printStackTrace();
            messageLabel.setText("Erro ao voltar para o login.");
        }
    }
}
