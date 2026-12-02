package com.sira;

import com.sira.service.AuthSession;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.stage.Stage;

import java.io.IOException;

public class App extends Application {

    private static Stage primaryStage;

    @Override
    public void start(Stage stage) throws IOException {
        primaryStage = stage;
        mostrarLogin();
        stage.show();
    }

    public static void mostrarLogin() throws IOException {
        AuthSession.cerrarSesion();
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/sira/view/LoginView.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root);
        primaryStage.setTitle("SIRA — Iniciar Sesión");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(440);
        primaryStage.setMinHeight(400);
        primaryStage.setResizable(true);
        primaryStage.centerOnScreen();
    }

    public static void mostrarVentanaPrincipal() throws IOException {
        FXMLLoader loader = new FXMLLoader(App.class.getResource("/com/sira/view/MainView.fxml"));
        Parent root = loader.load();

        Scene scene = new Scene(root);
        String rol = AuthSession.getUsuario() != null ? AuthSession.getUsuario().getRol() : "";
        primaryStage.setTitle("SIRA — Gestión Veterinaria (" + rol + ")");
        primaryStage.setScene(scene);
        primaryStage.setMinWidth(880);
        primaryStage.setMinHeight(580);
        primaryStage.centerOnScreen();
    }

    public static void main(String[] args) {
        launch(args);
    }
}
