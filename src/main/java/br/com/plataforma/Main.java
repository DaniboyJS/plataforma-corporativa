package br.com.plataforma;

import br.com.plataforma.config.ServiceContainer;
import br.com.plataforma.employee.repository.EmployeeRepository;
import br.com.plataforma.employee.service.EmployeeService;
import br.com.plataforma.login.controller.LoginController;

import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.stage.Stage;

public class Main extends Application {

    private ServiceContainer serviceContainer;

    @Override
    public void start(Stage stage) throws Exception {

        // Inicializa os serviços da aplicação
        EmployeeRepository employeeRepository = new EmployeeRepository();
        EmployeeService employeeService =
                new EmployeeService(employeeRepository);

        serviceContainer = new ServiceContainer(employeeService);

        // Carrega a tela de login
        FXMLLoader loader = new FXMLLoader(
                getClass().getResource("/fxml/login/login.fxml")
        );

        Scene scene = new Scene(loader.load());

        // Obtém o controller da tela de login
        LoginController controller = loader.getController();

        // Injeta os serviços da aplicação
        controller.setServiceContainer(serviceContainer);

        // Configura a janela
        stage.setTitle("Plataforma Corporativa");
        stage.setScene(scene);
        stage.setMinWidth(600);
        stage.setMinHeight(400);
        stage.show();
    }

    public ServiceContainer getServiceContainer() {
        return serviceContainer;
    }

    public static void main(String[] args) {
        launch(args);
    }
}