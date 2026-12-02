package com.sira.controller;

import com.sira.App;
import com.sira.model.Paciente;
import com.sira.model.Turno;
import com.sira.model.Usuario;
import com.sira.service.ApiClient;
import com.sira.service.ApiException;
import com.sira.service.AuthSession;
import javafx.application.Platform;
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
import javafx.stage.Modality;
import javafx.stage.Stage;

import java.io.IOException;
import java.net.URL;
import java.util.List;
import java.util.Optional;
import java.util.ResourceBundle;

public class MainController implements Initializable {

    @FXML private Label lblUsuarioBadge;
    @FXML private Label lblApiEstado;
    @FXML private Label lblUsuarioEstado;
    @FXML private Button btnCerrarSesion;
    @FXML private MenuItem menuNuevoPaciente;

    @FXML private TabPane tabPanePrincipal;
    @FXML private Tab tabPacientes;
    @FXML private Tab tabTurnos;

    // Tab Pacientes
    @FXML private TableView<Paciente> tablaPacientes;
    @FXML private TableColumn<Paciente, String> colNombre;
    @FXML private TableColumn<Paciente, String> colDni;
    @FXML private TableColumn<Paciente, String> colEspecie;
    @FXML private TableColumn<Paciente, String> colObraSocial;
    @FXML private TableColumn<Paciente, String> colEstado;
    @FXML private TableColumn<Paciente, String> colFechaAlta;

    @FXML private TextField txtBuscar;
    @FXML private Button btnBuscar;
    @FXML private Button btnNuevo;
    @FXML private Button btnEditar;
    @FXML private Button btnEliminarPaciente;
    @FXML private Button btnRefrescar;
    @FXML private Button btnSolicitarTurnoTop;

    @FXML private Label lblResumenTitulo;
    @FXML private Label lblResumenSub;
    @FXML private Label lblResumenDni;
    @FXML private Label lblResumenObraSocial;
    @FXML private Label lblResumenFecha;
    @FXML private Label lblResumenEstado;
    @FXML private Button btnAbrirFicha;
    @FXML private Button btnSolicitarTurnoCard;

    // Tab Turnos
    @FXML private TableView<Turno> tablaTurnos;
    @FXML private TableColumn<Turno, String> colTurnoPaciente;
    @FXML private TableColumn<Turno, String> colTurnoDni;
    @FXML private TableColumn<Turno, String> colTurnoFecha;
    @FXML private TableColumn<Turno, String> colTurnoMotivo;
    @FXML private TableColumn<Turno, String> colTurnoEstado;

    @FXML private TextField txtBuscarTurno;
    @FXML private ComboBox<String> cmbFiltroEstadoTurno;
    @FXML private Button btnNuevoTurno;
    @FXML private Button btnEditarTurno;
    @FXML private Button btnEliminarTurno;
    @FXML private Button btnRefrescarTurnos;

    private final ApiClient apiClient = new ApiClient();
    private final ObservableList<Paciente> listaPacientes = FXCollections.observableArrayList();
    private final ObservableList<Turno> listaTurnos = FXCollections.observableArrayList();

    @Override
    public void initialize(URL location, ResourceBundle resources) {
        configurarColumnas();
        configurarPermisosPorRol();
        configurarListeners();

        cargarPacientes("");
        cargarTurnos();
    }

    private void configurarColumnas() {
        colNombre.setCellValueFactory(new PropertyValueFactory<>("nombre"));
        colDni.setCellValueFactory(new PropertyValueFactory<>("dni"));
        colEspecie.setCellValueFactory(new PropertyValueFactory<>("especie"));
        colObraSocial.setCellValueFactory(new PropertyValueFactory<>("obraSocial"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colFechaAlta.setCellValueFactory(new PropertyValueFactory<>("fechaAlta"));
        tablaPacientes.setItems(listaPacientes);

        colTurnoPaciente.setCellValueFactory(new PropertyValueFactory<>("pacienteNombre"));
        colTurnoDni.setCellValueFactory(new PropertyValueFactory<>("pacienteDni"));
        colTurnoFecha.setCellValueFactory(new PropertyValueFactory<>("fecha"));
        colTurnoMotivo.setCellValueFactory(new PropertyValueFactory<>("motivo"));
        colTurnoEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        tablaTurnos.setItems(listaTurnos);

        cmbFiltroEstadoTurno.setItems(FXCollections.observableArrayList(
                "TODOS", "PENDIENTE", "CONFIRMADO", "ATENDIDO", "CANCELADO"
        ));
        cmbFiltroEstadoTurno.getSelectionModel().selectFirst();
    }

    private void configurarPermisosPorRol() {
        Usuario user = AuthSession.getUsuario();
        boolean esAdmin = AuthSession.isAdmin();

        if (user != null) {
            lblUsuarioEstado.setText(user.getNombre() + " (" + user.getEmail() + ") · rol: " + user.getRol());
            lblUsuarioBadge.setText(esAdmin ? "PERFIL: ADMIN" : "PERFIL: USER");
            lblUsuarioBadge.getStyleClass().setAll(esAdmin ? "role-badge-admin" : "role-badge-user");
        }

        // Las acciones de alta, modificación y borrado de pacientes y edición/borrado de turnos son exclusivas de admin
        setVisibleAndManaged(btnNuevo, esAdmin);
        setVisibleAndManaged(btnEliminarPaciente, esAdmin);
        setVisibleAndManaged(btnEditarTurno, esAdmin);
        setVisibleAndManaged(btnEliminarTurno, esAdmin);
        if (menuNuevoPaciente != null) {
            menuNuevoPaciente.setVisible(esAdmin);
        }

        btnNuevoTurno.setText(esAdmin ? "Nuevo turno" : "Solicitar turno");
    }

    private void configurarListeners() {
        tablaPacientes.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                actualizarResumen(newVal);
            } else {
                limpiarResumen();
            }
        });

        tablaPacientes.setRowFactory(tv -> {
            TableRow<Paciente> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty()) {
                    handleAbrirFicha(null);
                }
            });
            return row;
        });

        tablaTurnos.setRowFactory(tv -> {
            TableRow<Turno> row = new TableRow<>();
            row.setOnMouseClicked(event -> {
                if (event.getClickCount() == 2 && !row.isEmpty() && AuthSession.isAdmin()) {
                    handleEditarTurno(null);
                }
            });
            return row;
        });

        if (txtBuscar != null) {
            txtBuscar.textProperty().addListener((obs, oldVal, newVal) -> cargarPacientes(newVal));
        }
    }

    private void setVisibleAndManaged(Control control, boolean visible) {
        if (control != null) {
            control.setVisible(visible);
            control.setManaged(visible);
        }
    }

    private void cargarPacientes(String criterio) {
        try {
            List<Paciente> pacientes = apiClient.listarPacientes(criterio);
            listaPacientes.setAll(pacientes);
            lblApiEstado.setText("conectado (JWT)");

            if (!listaPacientes.isEmpty()) {
                tablaPacientes.getSelectionModel().selectFirst();
                actualizarResumen(listaPacientes.get(0));
            } else {
                limpiarResumen();
            }
        } catch (ApiException e) {
            manejarErrorApi("Error al consultar pacientes", e);
        }
    }

    private void cargarTurnos() {
        try {
            String criterio = txtBuscarTurno != null ? txtBuscarTurno.getText() : "";
            String estado = cmbFiltroEstadoTurno != null ? cmbFiltroEstadoTurno.getValue() : "TODOS";
            List<Turno> turnos = apiClient.listarTurnos(null, estado, criterio);
            listaTurnos.setAll(turnos);
            lblApiEstado.setText("conectado (JWT)");
        } catch (ApiException e) {
            manejarErrorApi("Error al consultar turnos", e);
        }
    }

    private void actualizarResumen(Paciente p) {
        if (p == null) {
            limpiarResumen();
            return;
        }
        lblResumenTitulo.setText("Resumen del paciente");
        lblResumenSub.setText(p.getNombre() + " · " + p.getEspecie() + " · " + p.getSexo());
        lblResumenDni.setText("DNI: " + p.getDni() + (p.getCodigo() != null && !p.getCodigo().isBlank() ? " (" + p.getCodigo() + ")" : ""));
        lblResumenObraSocial.setText("Obra Social: " + (p.getObraSocial() != null ? p.getObraSocial() : "-"));
        lblResumenFecha.setText("Fecha alta: " + p.getFechaAlta());
        lblResumenEstado.setText("Estado: " + p.getEstado());
    }

    private void limpiarResumen() {
        lblResumenTitulo.setText("Sin selección");
        lblResumenSub.setText("No hay paciente seleccionado");
        lblResumenDni.setText("");
        lblResumenObraSocial.setText("");
        lblResumenFecha.setText("");
        lblResumenEstado.setText("");
    }

    @FXML
    public void handleBuscar(ActionEvent event) {
        cargarPacientes(txtBuscar != null ? txtBuscar.getText() : "");
    }

    @FXML
    public void handleNuevo(ActionEvent event) {
        if (!AuthSession.isAdmin()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Permiso denegado", "Solo el perfil admin puede dar de alta pacientes.");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sira/view/AnimalFichaView.fxml"));
            Parent root = loader.load();

            AnimalFichaController controller = loader.getController();
            controller.setModoNuevo(true);

            Stage stage = new Stage();
            stage.setTitle("Nuevo Paciente");
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(btnNuevo.getScene().getWindow());
            stage.setScene(new Scene(root));
            stage.showAndWait();

            Paciente guardado = controller.getPacienteGuardado();
            if (guardado != null) {
                if (txtBuscar != null) txtBuscar.clear();
                cargarPacientes("");
                seleccionarPacientePorId(guardado.getId());
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void handleEditar(ActionEvent event) {
        handleAbrirFicha(event);
    }

    @FXML
    public void handleAbrirFicha(ActionEvent event) {
        Paciente seleccionado = tablaPacientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Seleccione un paciente", "Debe seleccionar un paciente de la tabla.");
            return;
        }
        try {
            Paciente detalle = apiClient.obtenerPaciente(seleccionado.getId());

            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sira/view/AnimalFichaView.fxml"));
            Parent root = loader.load();

            AnimalFichaController controller = loader.getController();
            controller.setPaciente(detalle);

            Stage stage = new Stage();
            stage.setTitle("Ficha del Paciente — " + detalle.getNombre());
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(tablaPacientes.getScene().getWindow());
            stage.setScene(new Scene(root));
            stage.showAndWait();

            cargarPacientes(txtBuscar != null ? txtBuscar.getText() : "");
            cargarTurnos();
            if (!controller.isEliminado()) {
                seleccionarPacientePorId(seleccionado.getId());
            }
        } catch (ApiException e) {
            manejarErrorApi("Error al cargar ficha", e);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void handleEliminarPaciente(ActionEvent event) {
        if (!AuthSession.isAdmin()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Permiso denegado", "Solo el perfil admin puede eliminar pacientes.");
            return;
        }
        Paciente seleccionado = tablaPacientes.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Seleccione un paciente", "Debe seleccionar un paciente para eliminar.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar eliminación");
        confirm.setHeaderText("¿Eliminar paciente " + seleccionado.getNombre() + "?");
        confirm.setContentText("Se eliminará también su historial de turnos asociados.");
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                apiClient.eliminarPaciente(seleccionado.getId());
                cargarPacientes(txtBuscar != null ? txtBuscar.getText() : "");
                cargarTurnos();
            } catch (ApiException e) {
                manejarErrorApi("Error al eliminar paciente", e);
            }
        }
    }

    @FXML
    public void handleRefrescar(ActionEvent event) {
        if (txtBuscar != null) {
            txtBuscar.clear();
        }
        cargarPacientes("");
        cargarTurnos();
    }

    @FXML
    public void handleIrATurnos(ActionEvent event) {
        tabPanePrincipal.getSelectionModel().select(tabTurnos);
        cargarTurnos();
    }

    @FXML
    public void handleSolicitarTurno(ActionEvent event) {
        Paciente seleccionado = tablaPacientes.getSelectionModel().getSelectedItem();
        abrirFormularioTurno(null, seleccionado);
    }

    @FXML
    public void handleNuevoTurno(ActionEvent event) {
        Paciente seleccionado = tablaPacientes.getSelectionModel().getSelectedItem();
        abrirFormularioTurno(null, seleccionado);
    }

    @FXML
    public void handleEditarTurno(ActionEvent event) {
        if (!AuthSession.isAdmin()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Permiso denegado", "Solo el perfil admin puede modificar turnos.");
            return;
        }
        Turno seleccionado = tablaTurnos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Seleccione un turno", "Debe seleccionar un turno de la lista.");
            return;
        }
        abrirFormularioTurno(seleccionado, null);
    }

    @FXML
    public void handleEliminarTurno(ActionEvent event) {
        if (!AuthSession.isAdmin()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Permiso denegado", "Solo el perfil admin puede eliminar turnos.");
            return;
        }
        Turno seleccionado = tablaTurnos.getSelectionModel().getSelectedItem();
        if (seleccionado == null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Seleccione un turno", "Debe seleccionar un turno para eliminar.");
            return;
        }

        Alert confirm = new Alert(Alert.AlertType.CONFIRMATION);
        confirm.setTitle("Confirmar eliminación");
        confirm.setHeaderText("¿Eliminar el turno de " + seleccionado.getPacienteNombre() + "?");
        confirm.setContentText("Fecha: " + seleccionado.getFecha() + " - " + seleccionado.getMotivo());
        Optional<ButtonType> result = confirm.showAndWait();
        if (result.isPresent() && result.get() == ButtonType.OK) {
            try {
                apiClient.eliminarTurno(seleccionado.getId());
                cargarTurnos();
            } catch (ApiException e) {
                manejarErrorApi("Error al eliminar turno", e);
            }
        }
    }

    @FXML
    public void handleBuscarTurnos(ActionEvent event) {
        cargarTurnos();
    }

    @FXML
    public void handleRefrescarTurnos(ActionEvent event) {
        if (txtBuscarTurno != null) txtBuscarTurno.clear();
        if (cmbFiltroEstadoTurno != null) cmbFiltroEstadoTurno.getSelectionModel().selectFirst();
        cargarTurnos();
    }

    private void abrirFormularioTurno(Turno turnoEditar, Paciente pacientePreseleccionado) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/com/sira/view/TurnoFormView.fxml"));
            Parent root = loader.load();

            TurnoFormController controller = loader.getController();
            controller.inicializarFormulario(turnoEditar, pacientePreseleccionado);

            Stage stage = new Stage();
            if (turnoEditar != null) {
                stage.setTitle("Editar Turno");
            } else {
                stage.setTitle(AuthSession.isAdmin() ? "Nuevo Turno" : "Solicitar Turno");
            }
            stage.initModality(Modality.WINDOW_MODAL);
            stage.initOwner(tablaPacientes.getScene().getWindow());
            stage.setScene(new Scene(root));
            stage.showAndWait();

            if (controller.getTurnoGuardado() != null) {
                cargarTurnos();
            }
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    private void seleccionarPacientePorId(int id) {
        for (Paciente p : listaPacientes) {
            if (p.getId() == id) {
                tablaPacientes.getSelectionModel().select(p);
                actualizarResumen(p);
                break;
            }
        }
    }

    @FXML
    public void handleCerrarSesion(ActionEvent event) {
        try {
            App.mostrarLogin();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }

    @FXML
    public void handleSalir() {
        Platform.exit();
    }

    private void manejarErrorApi(String titulo, ApiException e) {
        if (e.getStatusCode() == 401) {
            mostrarAlerta(Alert.AlertType.ERROR, "Sesión expirada", e.getMessage());
            handleCerrarSesion(null);
            return;
        }
        lblApiEstado.setText("error (" + e.getStatusCode() + ")");
        mostrarAlerta(Alert.AlertType.ERROR, titulo, e.getMessage());
    }

    private void mostrarAlerta(Alert.AlertType type, String titulo, String contenido) {
        Alert alert = new Alert(type);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(contenido);
        alert.showAndWait();
    }
}
