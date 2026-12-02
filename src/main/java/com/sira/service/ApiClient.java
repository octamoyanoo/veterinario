package com.sira.service;

import com.google.gson.Gson;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.google.gson.reflect.TypeToken;
import com.sira.model.Paciente;
import com.sira.model.Turno;
import com.sira.model.Usuario;

import java.io.IOException;
import java.lang.reflect.Type;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Cliente HTTP REST para comunicarse con el backend Node.js + Express.
 * Envía el token JWT en el header Authorization en cada petición protegida.
 */
public class ApiClient {

    private static final String DEFAULT_BASE_URL = "http://localhost:3001/api";

    private final String baseUrl;
    private final HttpClient httpClient;
    private final Gson gson;

    public ApiClient() {
        this(resolveBaseUrl());
    }

    public ApiClient(String baseUrl) {
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
        this.httpClient = HttpClient.newBuilder()
                .connectTimeout(Duration.ofSeconds(5))
                .build();
        this.gson = new Gson();
    }

    private static String resolveBaseUrl() {
        String prop = System.getProperty("sira.api.url");
        if (prop != null && !prop.isBlank()) {
            return prop.trim();
        }
        String env = System.getenv("SIRA_API_URL");
        if (env != null && !env.isBlank()) {
            return env.trim();
        }
        return DEFAULT_BASE_URL;
    }

    public boolean checkHealth() {
        try {
            HttpRequest request = HttpRequest.newBuilder()
                    .uri(URI.create(baseUrl + "/health"))
                    .timeout(Duration.ofSeconds(3))
                    .GET()
                    .build();
            HttpResponse<String> response = httpClient.send(request, HttpResponse.BodyHandlers.ofString());
            return response.statusCode() == 200;
        } catch (Exception e) {
            return false;
        }
    }

    public LoginResponse login(String email, String password) {
        Map<String, String> body = new HashMap<>();
        body.put("email", email);
        body.put("password", password);

        String json = send("POST", "/auth/login", gson.toJson(body), false);
        LoginResponse resp = gson.fromJson(json, LoginResponse.class);
        if (resp != null && resp.getToken() != null && resp.getUser() != null) {
            AuthSession.iniciarSesion(resp.getToken(), resp.getUser());
        }
        return resp;
    }

    public Usuario getCurrentUser() {
        String json = send("GET", "/auth/me", null, true);
        JsonObject obj = JsonParser.parseString(json).getAsJsonObject();
        return gson.fromJson(obj.get("user"), Usuario.class);
    }

    public List<Paciente> listarPacientes(String criterio) {
        String path = "/pacientes";
        if (criterio != null && !criterio.trim().isEmpty()) {
            path += "?q=" + URLEncoder.encode(criterio.trim(), StandardCharsets.UTF_8);
        }
        String json = send("GET", path, null, true);
        Type listType = new TypeToken<List<Paciente>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    public Paciente obtenerPaciente(int id) {
        String json = send("GET", "/pacientes/" + id, null, true);
        return gson.fromJson(json, Paciente.class);
    }

    public Paciente crearPaciente(Paciente paciente) {
        String json = send("POST", "/pacientes", gson.toJson(paciente), true);
        return gson.fromJson(json, Paciente.class);
    }

    public Paciente actualizarPaciente(int id, Paciente paciente) {
        String json = send("PUT", "/pacientes/" + id, gson.toJson(paciente), true);
        return gson.fromJson(json, Paciente.class);
    }

    public void eliminarPaciente(int id) {
        send("DELETE", "/pacientes/" + id, null, true);
    }

    public List<Turno> listarTurnos(Integer pacienteId, String estado, String criterio) {
        StringBuilder path = new StringBuilder("/turnos");
        String sep = "?";
        if (pacienteId != null) {
            path.append(sep).append("pacienteId=").append(pacienteId);
            sep = "&";
        }
        if (estado != null && !estado.isBlank() && !"TODOS".equalsIgnoreCase(estado)) {
            path.append(sep).append("estado=").append(URLEncoder.encode(estado.trim(), StandardCharsets.UTF_8));
            sep = "&";
        }
        if (criterio != null && !criterio.isBlank()) {
            path.append(sep).append("q=").append(URLEncoder.encode(criterio.trim(), StandardCharsets.UTF_8));
        }
        String json = send("GET", path.toString(), null, true);
        Type listType = new TypeToken<List<Turno>>() {}.getType();
        return gson.fromJson(json, listType);
    }

    public Turno crearTurno(Turno turno) {
        String json = send("POST", "/turnos", gson.toJson(turno), true);
        return gson.fromJson(json, Turno.class);
    }

    public Turno actualizarTurno(int id, Turno turno) {
        String json = send("PUT", "/turnos/" + id, gson.toJson(turno), true);
        return gson.fromJson(json, Turno.class);
    }

    public void eliminarTurno(int id) {
        send("DELETE", "/turnos/" + id, null, true);
    }

    private String send(String method, String path, String body, boolean withAuth) {
        HttpRequest.Builder builder = HttpRequest.newBuilder()
                .uri(URI.create(baseUrl + path))
                .timeout(Duration.ofSeconds(10))
                .header("Accept", "application/json");

        if (withAuth) {
            String token = AuthSession.getToken();
            if (token != null && !token.isBlank()) {
                builder.header("Authorization", "Bearer " + token);
            }
        }

        if ("POST".equals(method) || "PUT".equals(method)) {
            builder.header("Content-Type", "application/json; charset=UTF-8");
            builder.method(method, HttpRequest.BodyPublishers.ofString(body != null ? body : "{}"));
        } else if ("DELETE".equals(method)) {
            builder.DELETE();
        } else {
            builder.GET();
        }

        try {
            HttpResponse<String> response = httpClient.send(builder.build(), HttpResponse.BodyHandlers.ofString());
            int status = response.statusCode();
            String respBody = response.body() != null ? response.body() : "";

            if (status >= 200 && status < 300) {
                return respBody;
            }

            String errorMsg = extractErrorMessage(respBody, status);
            throw new ApiException(status, errorMsg);
        } catch (ApiException e) {
            throw e;
        } catch (IOException e) {
            throw new ApiException("No se pudo conectar con el servidor SIRA (" + baseUrl + "). Verifique que el backend este ejecutandose.", e);
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
            throw new ApiException("La solicitud fue interrumpida.", e);
        }
    }

    private String extractErrorMessage(String body, int status) {
        try {
            JsonObject obj = JsonParser.parseString(body).getAsJsonObject();
            if (obj.has("error") && !obj.get("error").isJsonNull()) {
                return obj.get("error").getAsString();
            }
        } catch (Exception ignored) {
        }
        return "Error HTTP " + status;
    }

    public static class LoginResponse {
        private String token;
        private Usuario user;

        public String getToken() {
            return token;
        }

        public Usuario getUser() {
            return user;
        }
    }
}
