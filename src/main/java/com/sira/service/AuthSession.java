package com.sira.service;

import com.sira.model.Usuario;

import java.util.prefs.Preferences;

/**
 * Mantiene en el cliente únicamente el JWT y la sesión del usuario autenticado.
 * No almacena datos de negocio localmente.
 */
public class AuthSession {
    private static final String PREF_KEY_JWT = "sira_jwt_token";
    private static final Preferences PREFS = Preferences.userNodeForPackage(AuthSession.class);

    private static String token;
    private static Usuario usuario;

    private AuthSession() {
    }

    public static void iniciarSesion(String jwtToken, Usuario user) {
        token = jwtToken;
        usuario = user;
        if (jwtToken != null && !jwtToken.isBlank()) {
            PREFS.put(PREF_KEY_JWT, jwtToken);
        }
    }

    public static void cerrarSesion() {
        token = null;
        usuario = null;
        PREFS.remove(PREF_KEY_JWT);
    }

    public static String getToken() {
        return token;
    }

    public static String getStoredToken() {
        return PREFS.get(PREF_KEY_JWT, null);
    }

    public static Usuario getUsuario() {
        return usuario;
    }

    public static boolean isAutenticado() {
        return token != null && !token.isBlank() && usuario != null;
    }

    public static boolean isAdmin() {
        return usuario != null && usuario.isAdmin();
    }
}
