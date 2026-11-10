package br.com.plataforma;

import javafx.application.Application;
import javafx.scene.Scene;
import javafx.scene.control.Label;
import javafx.scene.layout.StackPane;
import javafx.stage.Stage;

public class Main extends Application {

    @Override
    public void start(Stage stage) {
        Label label = new Label("Plataforma Corporativa");

        StackPane root = new StackPane(label);
        Scene scene = new Scene(root, 800, 500);

        stage.setTitle("Plataforma Corporativa");
        stage.setScene(scene);
        stage.show();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
//TESTE DO GITHUB HEHE