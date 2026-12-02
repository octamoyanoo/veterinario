package com.sira.controller;

import com.sira.App;
import com.sira.service.ApiClient;
import com.sira.service.ApiException;
import javafx.application.Platform;
import javafx.concurrent.Task;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

import java.net.URL;
import java.util.ResourceBundle;

public class LoginController implements Initializable {

    @FXML private TextField txtEmail;
    @FXML private PasswordField txtPassword;
    @FXML private Button btnIngresar;
    @FXML private Button btnSalir;
    @FXML private Label lblError;
    @FXML private Label lblEstadoApi;

    private final ApiClient apiClient = new ApiClient();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        txtEmail.textProperty().addListener((obs, o, n) -> ocultarError());
        txtPassword.textProperty().addListener((obs, o, n) -> ocultarError());

        // Verificar conectividad inicial con la API REST sin bloquear la UI
        Task<Boolean> healthTask = new Task<>() {
            @Override
            protected Boolean call() {
                return apiClient.checkHealth();
            }
        };
        healthTask.setOnSucceeded(e -> {
            boolean ok = Boolean.TRUE.equals(healthTask.getValue());
            lblEstadoApi.setText(ok ? "conectado (http://localhost:3001)" : "sin conexión con backend");
        });
        Thread t = new Thread(healthTask);
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleLogin(ActionEvent event) {
        ocultarError();
        txtEmail.getStyleClass().remove("text-field-error");
        txtPassword.getStyleClass().remove("text-field-error");

        String email = txtEmail.getText() != null ? txtEmail.getText().trim() : "";
        String password = txtPassword.getText() != null ? txtPassword.getText() : "";

        boolean invalido = false;
        if (email.isEmpty()) {
            if (!txtEmail.getStyleClass().contains("text-field-error")) {
                txtEmail.getStyleClass().add("text-field-error");
            }
            invalido = true;
        }
        if (password.isEmpty()) {
            if (!txtPassword.getStyleClass().contains("text-field-error")) {
                txtPassword.getStyleClass().add("text-field-error");
            }
            invalido = true;
        }
        if (invalido) {
            mostrarError("Debe ingresar su email y clave.");
            return;
        }

        btnIngresar.setDisable(true);
        btnIngresar.setText("Validando...");

        Task<ApiClient.LoginResponse> loginTask = new Task<>() {
            @Override
            protected ApiClient.LoginResponse call() {
                return apiClient.login(email, password);
            }
        };

        loginTask.setOnSucceeded(e -> {
            btnIngresar.setDisable(false);
            btnIngresar.setText("Ingresar");
            try {
                App.mostrarVentanaPrincipal();
            } catch (Exception ex) {
                mostrarError("No se pudo abrir la ventana principal: " + ex.getMessage());
            }
        });

        loginTask.setOnFailed(e -> {
            btnIngresar.setDisable(false);
            btnIngresar.setText("Ingresar");
            Throwable err = loginTask.getException();
            if (err instanceof ApiException) {
                mostrarError(err.getMessage());
            } else {
                mostrarError("Error al iniciar sesión: " + (err != null ? err.getMessage() : "desconocido"));
            }
        });

        Thread t = new Thread(loginTask);
        t.setDaemon(true);
        t.start();
    }

    @FXML
    public void handleSalir() {
        Platform.exit();
    }

    private void mostrarError(String mensaje) {
        if (lblError != null) {
            lblError.setText(mensaje);
            lblError.setVisible(true);
            lblError.setManaged(true);
        }
    }

    private void ocultarError() {
        txtEmail.getStyleClass().remove("text-field-error");
        txtPassword.getStyleClass().remove("text-field-error");
        if (lblError != null) {
            lblError.setVisible(false);
            lblError.setManaged(false);
        }
    }
}
