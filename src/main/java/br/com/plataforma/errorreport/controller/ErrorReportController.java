package br.com.plataforma.errorreport.controller;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.errorreport.repository.ErrorReportRepository;
import br.com.plataforma.errorreport.service.ErrorReportService;
import br.com.plataforma.login.repository.UserRepository;
import br.com.plataforma.login.controller.LoginController;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;

public class ErrorReportController {

    @FXML
    private TextField nameField;

    @FXML
    private TextField emailField;

    @FXML
    private TextArea descriptionField;

    @FXML
    private Label messageLabel;

    private ErrorReportService errorReportService;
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

        messageLabel.setText("");

        ErrorReportRepository errorReportRepository =
                new ErrorReportRepository();

        UserRepository userRepository =
                new UserRepository();

        errorReportService = new ErrorReportService(
                errorReportRepository,
                userRepository
        );
    }

    @FXML
    private void handleSubmitReport() {

        String name = nameField.getText();
        String email = emailField.getText();
        String description = descriptionField.getText();

        try {

            errorReportService.submitReport(
                    name,
                    email,
                    description
            );

            messageLabel.setText(
                    "Relato enviado com sucesso ao RH!"
            );

            nameField.clear();
            emailField.clear();
            descriptionField.clear();

        } catch (IllegalArgumentException e) {

            messageLabel.setText(e.getMessage());

        } catch (RuntimeException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Não foi possível enviar o relato. Tente novamente."
            );
        }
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

            Stage stage = (Stage) messageLabel
                    .getScene()
                    .getWindow();

            stage.setScene(scene);
            stage.setTitle("Plataforma Corporativa");

        } catch (IOException | RuntimeException e) {

            e.printStackTrace();

            messageLabel.setText(
                    "Erro ao retornar para o login."
            );
        }
    }
}
