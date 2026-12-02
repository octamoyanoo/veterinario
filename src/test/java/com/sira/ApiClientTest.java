package com.sira;

import com.sira.model.Paciente;
import com.sira.model.Turno;
import com.sira.service.ApiClient;
import com.sira.service.ApiException;
import com.sira.service.AuthSession;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpServer;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.OutputStream;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

public class ApiClientTest {

    private HttpServer server;

    @AfterEach
    void tearDown() {
        AuthSession.cerrarSesion();
        if (server != null) {
            server.stop(0);
        }
    }

    @Test
    public void testLoginYEnvioDeJwtEnRequests() throws IOException {
        AtomicReference<String> authHeaderCapturado = new AtomicReference<>();

        server = HttpServer.create(new InetSocketAddress(0), 0);
        server.createContext("/api/auth/login", ex -> responderJson(ex, 200,
                "{\"token\":\"jwt-abc-123\",\"user\":{\"id\":1,\"nombre\":\"Admin\",\"email\":\"admin@sira.com\",\"rol\":\"admin\"}}"));

        server.createContext("/api/pacientes", ex -> {
            authHeaderCapturado.set(ex.getRequestHeaders().getFirst("Authorization"));
            if ("GET".equals(ex.getRequestMethod())) {
                responderJson(ex, 200,
                        "[{\"id\":1,\"codigo\":\"A-001\",\"nombre\":\"Luna\",\"dni\":\"38451200\",\"especie\":\"Perro\",\"sexo\":\"hembra\",\"obra_social\":\"OSDE Vet\",\"estado\":\"EN_REFUGIO\",\"fecha_alta\":\"2026-08-12\"}]");
            } else if ("POST".equals(ex.getRequestMethod())) {
                responderJson(ex, 201,
                        "{\"id\":2,\"codigo\":\"A-002\",\"nombre\":\"Thor\",\"dni\":\"40111222\",\"especie\":\"Perro\",\"sexo\":\"macho\",\"obra_social\":\"Particular\",\"estado\":\"ACTIVO\",\"fecha_alta\":\"2026-12-02\"}");
            } else {
                responderJson(ex, 405, "{\"error\":\"Method not allowed\"}");
            }
        });

        server.createContext("/api/turnos", ex -> {
            authHeaderCapturado.set(ex.getRequestHeaders().getFirst("Authorization"));
            if ("GET".equals(ex.getRequestMethod())) {
                responderJson(ex, 200,
                        "[{\"id\":1,\"paciente_id\":1,\"fecha\":\"2026-12-10 09:30\",\"motivo\":\"Vacuna\",\"estado\":\"CONFIRMADO\",\"paciente_nombre\":\"Luna\",\"paciente_dni\":\"38451200\",\"paciente_especie\":\"Perro\"}]");
            } else if ("POST".equals(ex.getRequestMethod())) {
                responderJson(ex, 201,
                        "{\"id\":2,\"paciente_id\":1,\"fecha\":\"2026-12-15 10:00\",\"motivo\":\"Control\",\"estado\":\"PENDIENTE\",\"paciente_nombre\":\"Luna\",\"paciente_dni\":\"38451200\",\"paciente_especie\":\"Perro\"}");
            } else {
                responderJson(ex, 403, "{\"error\":\"Acceso denegado\"}");
            }
        });
        server.start();

        int port = server.getAddress().getPort();
        ApiClient client = new ApiClient("http://127.0.0.1:" + port + "/api");

        ApiClient.LoginResponse loginResp = client.login("admin@sira.com", "admin123");
        assertEquals("jwt-abc-123", loginResp.getToken());
        assertTrue(AuthSession.isAdmin());

        List<Paciente> pacientes = client.listarPacientes("Luna");
        assertEquals("Bearer jwt-abc-123", authHeaderCapturado.get());
        assertEquals(1, pacientes.size());
        assertEquals("Luna", pacientes.get(0).getNombre());

        Paciente nuevo = new Paciente();
        nuevo.setNombre("Thor");
        nuevo.setDni("40111222");
        nuevo.setEspecie("Perro");
        Paciente creado = client.crearPaciente(nuevo);
        assertEquals(2, creado.getId());
        assertEquals("Thor", creado.getNombre());

        List<Turno> turnos = client.listarTurnos(null, "TODOS", "");
        assertEquals(1, turnos.size());
        assertEquals("Vacuna", turnos.get(0).getMotivo());

        Turno solicitud = new Turno();
        solicitud.setPacienteId(1);
        solicitud.setFecha("2026-12-15 10:00");
        solicitud.setMotivo("Control");
        Turno turnoCreado = client.crearTurno(solicitud);
        assertEquals("PENDIENTE", turnoCreado.getEstado());

        ApiException err = assertThrows(ApiException.class, () -> client.eliminarTurno(1));
        assertEquals(403, err.getStatusCode());
    }

    private void responderJson(HttpExchange exchange, int status, String json) throws IOException {
        byte[] bytes = json.getBytes(StandardCharsets.UTF_8);
        exchange.getResponseHeaders().set("Content-Type", "application/json; charset=UTF-8");
        exchange.sendResponseHeaders(status, bytes.length);
        try (OutputStream os = exchange.getResponseBody()) {
            os.write(bytes);
        }
    }
}
