package com.sira.controller;

import com.sira.model.Paciente;
import com.sira.model.Turno;
import com.sira.service.ApiClient;
import com.sira.service.ApiException;
import com.sira.service.AuthSession;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.fxml.Initializable;
import javafx.scene.Parent;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.VBox;
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.time.LocalDate;
import java.util.Optional;
import java.util.ResourceBundle;

public class AnimalFichaController implements Initializable {

    @FXML private Label lblTituloVentana;
    @FXML private Label lblHeaderTag;
    @FXML private Label lblHeaderDesc;
    @FXML private Label lblMensajeError;

    @FXML private TextField txtNombre;
    @FXML private Label lblErrorNombre;

    @FXML private TextField txtDni;
    @FXML private Label lblErrorDni;

    @FXML private TextField txtEspecie;
    @FXML private Label lblErrorEspecie;

    @FXML private TextField txtSexo;
    @FXML private TextField txtCodigo;
    @FXML private TextField txtObraSocial;
    @FXML private TextField txtEstado;
    @FXML private TextField txtFechaAlta;

    @FXML private VBox seccionTurnos;
    @FXML private TableView<Turno> tablaTurnosAsociados;
    @FXML private TableColumn<Turno, String> colTurnoFecha;
    @FXML private TableColumn<Turno, String> colTurnoMotivo;
    @FXML private TableColumn<Turno, String> colTurnoEstado;
    @FXML private Button btnNuevoTurnoPaciente;

    @FXML private Button btnGuardar;
    @FXML private Button btnDeshacer;
    @FXML private Button btnEliminar;
    @FXML private Button btnCerrar;

    private final ApiClient apiClient = new ApiClient();
    private final ObservableList<Turno> turnosList = FXCollections.observableArrayList();

    private Paciente pacienteActual;
    private Paciente pacienteGuardado;
    private boolean modoNuevo = false;
    private boolean eliminado = false;

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        colTurnoFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colTurnoMotivo.setCellValueFactory(new PropertyValueFactory<>("motivo"));
        colTurnoEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        tablaTurnosAsociados.setItems(turnosList);

        txtNombre.textProperty().addListener((obs, o, n) -> {
            if (n != null && !n.trim().isEmpty()) {
                limpiarErrorCampo(txtNombre, lblErrorNombre);
            }
        });
        txtDni.textProperty().addListener((obs, o, n) -> {
            if (n != null && !n.trim().isEmpty()) {
                limpiarErrorCampo(txtDni, lblErrorDni);
            }
        });
        txtEspecie.textProperty().addListener((obs, o, n) -> {
            if (n != null && !n.trim().isEmpty()) {
                limpiarErrorCampo(txtEspecie, lblErrorEspecie);
            }
        });
    }

    public void setModoNuevo(boolean modoNuevo) {
        this.modoNuevo = modoNuevo;
        this.pacienteActual = null;
        this.pacienteGuardado = null;
        this.eliminado = false;

        lblTituloVentana.setText("Nuevo Paciente (Admin)");
        lblHeaderTag.setText("Alta de Paciente");
        lblHeaderDesc.setText("Complete los datos obligatorios: Nombre, DNI y Especie");

        txtNombre.clear();
        txtDni.clear();
        txtEspecie.clear();
        txtCodigo.clear();
        txtSexo.setText("hembra");
        txtObraSocial.setText("Particular");
        txtEstado.setText("EN_TRATAMIENTO");
        txtFechaAlta.setText(LocalDate.now().toString());

        limpiarTodosLosErrores();
        aplicarPermisosEdicion(true);

        if (seccionTurnos != null) {
            seccionTurnos.setVisible(false);
            seccionTurnos.setManaged(false);
        }
        if (btnEliminar != null) {
            btnEliminar.setVisible(false);
            btnEliminar.setManaged(false);
        }
    }

    public void setPaciente(Paciente paciente) {
        this.modoNuevo = false;
        this.pacienteActual = paciente;
        this.pacienteGuardado = null;
        this.eliminado = false;

        boolean esAdmin = AuthSession.isAdmin();

        lblTituloVentana.setText("Ficha del Paciente");
        lblHeaderTag.setText("Paciente #" + paciente.getId() + " · DNI: " + paciente.getDni());
        lblHeaderDesc.setText(esAdmin
                ? "Modo edición (Admin) — Puede modificar datos y gestionar turnos"
                : "Modo consulta (User) — Puede consultar datos y solicitar un turno");

        txtNombre.setText(paciente.getNombre());
        txtDni.setText(paciente.getDni());
        txtEspecie.setText(paciente.getEspecie());
        txtCodigo.setText(paciente.getCodigo() != null ? paciente.getCodigo() : "");
        txtSexo.setText(paciente.getSexo() != null ? paciente.getSexo() : "hembra");
        txtObraSocial.setText(paciente.getObraSocial() != null ? paciente.getObraSocial() : "Particular");
        txtEstado.setText(paciente.getEstado() != null ? paciente.getEstado() : "EN_TRATAMIENTO");
        txtFechaAlta.setText(paciente.getFechaAlta() != null ? paciente.getFechaAlta() : LocalDate.now().toString());

        turnosList.setAll(paciente.getTurnos());
        limpiarTodosLosErrores();
        aplicarPermisosEdicion(esAdmin);

        if (seccionTurnos != null) {
            seccionTurnos.setVisible(true);
            seccionTurnos.setManaged(true);
        }
        if (btnNuevoTurnoPaciente != null) {
            btnNuevoTurnoPaciente.setText(esAdmin ? "Nuevo turno" : "Solicitar turno");
        }
    }

    private void aplicarPermisosEdicion(boolean editable) {
        txtNombre.setEditable(editable);
        txtDni.setEditable(editable);
        txtEspecie.setEditable(editable);
        txtCodigo.setEditable(editable);
        txtSexo.setEditable(editable);
        txtObraSocial.setEditable(editable);
        txtEstado.setEditable(editable);
        txtFechaAlta.setEditable(editable);

        btnGuardar.setVisible(editable);
        btnGuardar.setManaged(editable);
        btnDeshacer.setVisible(editable);
        btnDeshacer.setManaged(editable);
        btnEliminar.setVisible(editable && !modoNuevo);
        btnEliminar.setManaged(editable && !modoNuevo);
    }

    public Paciente getPacienteGuardado() {
        return pacienteGuardado;
    }

    public boolean isEliminado() {
        return eliminado;
    }

    @FXML
    public void handleGuardar(ActionEvent event) {
        if (!AuthSession.isAdmin()) {
            mostrarBannerError("Solo el perfil admin puede guardar cambios en pacientes.");
            return;
        }
        limpiarTodosLosErrores();

        String nombre = texto(txtNombre);
        String dni = texto(txtDni);
        String especie = texto(txtEspecie);
        String codigo = texto(txtCodigo);
        String sexo = texto(txtSexo).isEmpty() ? "hembra" : texto(txtSexo);
        String obraSocial = texto(txtObraSocial).isEmpty() ? "Particular" : texto(txtObraSocial);
        String estado = texto(txtEstado).isEmpty() ? "EN_TRATAMIENTO" : texto(txtEstado);
        String fechaAlta = texto(txtFechaAlta).isEmpty() ? LocalDate.now().toString() : texto(txtFechaAlta);

        boolean hayError = false;
        if (nombre.isEmpty()) {
            marcarErrorCampo(txtNombre, lblErrorNombre);
            hayError = true;
        }
        if (dni.isEmpty()) {
            marcarErrorCampo(txtDni, lblErrorDni);
            hayError = true;
        }
        if (especie.isEmpty()) {
            marcarErrorCampo(txtEspecie, lblErrorEspecie);
            hayError = true;
        }

        if (hayError) {
            mostrarBannerError("¡Atención! Complete los datos obligatorios marcados en rojo.");
            return;
        }

        Paciente payload = new Paciente();
        payload.setCodigo(codigo.isEmpty() ? null : codigo);
        payload.setNombre(nombre);
        payload.setDni(dni);
        payload.setEspecie(especie);
        payload.setSexo(sexo);
        payload.setObraSocial(obraSocial);
        payload.setEstado(estado);
        payload.setFechaAlta(fechaAlta);

        try {
            if (modoNuevo) {
                this.pacienteGuardado = apiClient.crearPaciente(payload);
            } else if (pacienteActual != null) {
                this.pacienteGuardado = apiClient.actualizarPaciente(pacienteActual.getId(), payload);
            }
            Stage stage = (Stage) btnGuardar.getScene().getWindow();
            stage.close();
        } catch (ApiException e) {
            mostrarBannerError(e.getMessage());
        }
    }

    @FXML
    public void handleEliminar(ActionEvent event) {
        if (!AuthSession.isAdmin() || pacienteActual == null) {
            return;
        }
        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar eliminación");
        confirm.setHeaderText("¿Eliminar a " + pacienteActual.getNombre() + "?");
        confirm.setContentText("Esta acción eliminará al paciente y sus turnos asociados.");
        Optional<ButtonType> res = confirm.showAndWait();
        if (res.isPresent() && res.get() == ButtonType.OK) {
            try {
                apiClient.eliminarPaciente(pacienteActual.getId());
                this.eliminado = true;
                Stage stage = (Stage) btnEliminar.getScene().getWindow();
                stage.close();
            } catch (ApiException e) {
                mostrarBannerError(e.getMessage());
            }
        }
    }

    @FXML
    public void handleNuevoTurnoPaciente(ActionEvent event) {
        if (pacienteActual == null) {
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sira/view/TurnoFormView.fxml"));
            Parent root = loader.load();

            TurnoFormController controller = loader.getController();
            controller.inicializarFormulario(null, pacienteActual);

            Stage stage = new Stage();
            stage.setTitle(AuthSession.isAdmin() ? "Nuevo Turno" : "Solicitar Turno");
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(btnCerrar.getScene().getWindow());
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (controller.getTurnoGuardado() != null) {
                Paciente actualizado = apiClient.obtenerPaciente(pacienteActual.getId());
                turnosList.setAll(actualizado.getTurnos());
            }
        } catch (IOException | ApiException e) {
            mostrarBannerError(e.getMessage());
        }
    }

    @FXML
    public void handleDeshacer(ActionEvent event) {
        limpiarTodosLosErrores();
        if (modoNuevo) {
            setModoNuevo(true);
        } else if (pacienteActual != null) {
            setPaciente(pacienteActual);
        }
    }

    @FXML
    public void handleCerrar(ActionEvent event) {
        Stage stage = (Stage) btnCerrar.getScene().getWindow();
        stage.close();
    }

    private String texto(TextField tf) {
        return tf.getText() != null ? tf.getText().trim() : "";
    }

    private void mostrarBannerError(String msg) {
        if (lblMensajeError != null) {
            lblMensajeError.setText(msg);
            lblMensajeError.setVisible(true);
            lblMensajeError.setManaged(true);
        }
    }

    private void marcarErrorCampo(TextField campo, Label labelError) {
        if (!campo.getStyleClass().contains("text-field-error")) {
            campo.getStyleClass().add("text-field-error");
        }
        if (labelError != null) {
            labelError.setVisible(true);
            labelError.setManaged(true);
        }
    }

    private void limpiarErrorCampo(TextField campo, Label labelError) {
        campo.getStyleClass().remove("text-field-error");
        if (labelError != null) {
            labelError.setVisible(false);
            labelError.setManaged(false);
        }
        if (!txtNombre.getStyleClass().contains("text-field-error")
                && !txtDni.getStyleClass().contains("text-field-error")
                && !txtEspecie.getStyleClass().contains("text-field-error")) {
            if (lblMensajeError != null) {
                lblMensajeError.setVisible(false);
                lblMensajeError.setManaged(false);
            }
        }
    }

    private void limpiarTodosLosErrores() {
        txtNombre.getStyleClass().remove("text-field-error");
        txtDni.getStyleClass().remove("text-field-error");
        txtEspecie.getStyleClass().remove("text-field-error");
        for (Label lbl : new Label[]{lblErrorNombre, lblErrorDni, lblErrorEspecie, lblMensajeError}) {
            if (lbl != null) {
                lbl.setVisible(false);
                lbl.setManaged(false);
            }
        }
    }
}
