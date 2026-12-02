package com.sira.controller;

import com.sira.model.Paciente;
import com.sira.model.Turno;
import com.sira.service.ApiClient;
import com.sira.service.ApiException;
import com.sira.service.AuthSession;
import javafx.collections.FXCollections;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.Initializable;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.stage.Stage;

import java.net.URL;
import java.time.LocalDate;
import java.util.List;
import java.util.ResourceBundle;

public class TurnoFormController implements Initializable {

    @FXML private Label lblTituloVentana;
    @FXML private Label lblSubtitulo;
    @FXML private Label lblMensajeError;

    @FXML private ComboBox<Paciente> cmbPaciente;
    @FXML private TextField txtFecha;
    @FXML private ComboBox<String> cmbEstado;
    @FXML private TextField txtMotivo;

    @FXML private Button btnGuardar;
    @FXML private Button btnCancelar;

    private final ApiClient apiClient = new ApiClient();
    private Turno turnoEditar;
    private Turno turnoGuardado;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        cmbEstado.setItems(FXCollections.observableArrayList(
                "PENDIENTE", "CONFIRMADO", "ATENDIDO", "CANCELADO"
        ));
        cmbEstado.getSelectionModel().select("PENDIENTE");
        txtFecha.setText(LocalDate.now().plusDays(1) + " 10:00");

        txtFecha.textProperty().addListener((obs, o, n) -> ocultarError());
        txtMotivo.textProperty().addListener((obs, o, n) -> ocultarError());
    }

    public void inicializarFormulario(Turno turnoEditar, Paciente pacientePreseleccionado) {
        this.turnoEditar = turnoEditar;
        this.turnoGuardado = null;

        try {
            List<Paciente> pacientes = apiClient.listarPacientes("");
            cmbPaciente.setItems(FXCollections.observableArrayList(pacientes));

            if (turnoEditar != null) {
                for (Paciente p : pacientes) {
                    if (p.getId() == turnoEditar.getPacienteId()) {
                        cmbPaciente.getSelectionModel().select(p);
                        break;
                    }
                }
            } else if (pacientePreseleccionado != null) {
                for (Paciente p : pacientes) {
                    if (p.getId() == pacientePreseleccionado.getId()) {
                        cmbPaciente.getSelectionModel().select(p);
                        break;
                    }
                }
            } else if (!pacientes.isEmpty()) {
                cmbPaciente.getSelectionModel().selectFirst();
            }
        } catch (ApiException e) {
            mostrarError(e.getMessage());
        }

        boolean esAdmin = AuthSession.isAdmin();

        if (turnoEditar != null) {
            lblTituloVentana.setText("Editar Turno #" + turnoEditar.getId());
            lblSubtitulo.setText("Modifique fecha, motivo o estado del turno");
            txtFecha.setText(turnoEditar.getFecha());
            txtMotivo.setText(turnoEditar.getMotivo());
            cmbEstado.getSelectionModel().select(turnoEditar.getEstado());
            cmbEstado.setDisable(!esAdmin);
        } else {
            lblTituloVentana.setText(esAdmin ? "Nuevo Turno (Admin)" : "Solicitar Turno (User)");
            lblSubtitulo.setText(esAdmin
                    ? "Asignar turno o atención veterinaria"
                    : "La solicitud se registrará con estado PENDIENTE");
            if (!esAdmin) {
                cmbEstado.getSelectionModel().select("PENDIENTE");
                cmbEstado.setDisable(true);
            } else {
                cmbEstado.getSelectionModel().select("CONFIRMADO");
                cmbEstado.setDisable(false);
            }
        }
    }

    public Turno getTurnoGuardado() {
        return turnoGuardado;
    }

    @FXML
    public void handleGuardar(ActionEvent event) {
        ocultarError();

        Paciente paciente = cmbPaciente.getValue();
        String fecha = txtFecha.getText() != null ? txtFecha.getText().trim() : "";
        String motivo = txtMotivo.getText() != null ? txtMotivo.getText().trim() : "";
        String estado = cmbEstado.getValue() != null ? cmbEstado.getValue() : "PENDIENTE";

        boolean invalido = false;
        if (paciente == null) {
            invalido = true;
        }
        if (fecha.isEmpty()) {
            txtFecha.getStyleClass().add("text-field-error");
            invalido = true;
        }
        if (motivo.isEmpty()) {
            txtMotivo.getStyleClass().add("text-field-error");
            invalido = true;
        }

        if (invalido) {
            mostrarError("Debe seleccionar un paciente e ingresar fecha y motivo.");
            return;
        }

        Turno payload = new Turno();
        payload.setPacienteId(paciente.getId());
        payload.setFecha(fecha);
        payload.setMotivo(motivo);
        payload.setEstado(estado);

        try {
            if (turnoEditar != null) {
                this.turnoGuardado = apiClient.actualizarTurno(turnoEditar.getId(), payload);
            } else {
                this.turnoGuardado = apiClient.crearTurno(payload);
            }
            Stage stage = (Stage) btnGuardar.getScene().getWindow();
            stage.close();
        } catch (ApiException e) {
            mostrarError(e.getMessage());
        }
    }

    @FXML
    public void handleCancelar(ActionEvent event) {
        Stage stage = (Stage) btnCancelar.getScene().getWindow();
        stage.close();
    }

    private void mostrarError(String msg) {
        if (lblMensajeError != null) {
            lblMensajeError.setText(msg);
            lblMensajeError.setVisible(true);
            lblMensajeError.setManaged(true);
        }
    }

    private void ocultarError() {
        txtFecha.getStyleClass().remove("text-field-error");
        txtMotivo.getStyleClass().remove("text-field-error");
        if (lblMensajeError != null) {
            lblMensajeError.setVisible(false);
            lblMensajeError.setManaged(false);
        }
    }
}
