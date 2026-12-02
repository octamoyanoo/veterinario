package com.sira;

import com.sira.model.Paciente;
import com.sira.model.Turno;
import com.sira.model.Usuario;
import com.sira.service.AuthSession;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

public class PacienteTest {

    @AfterEach
    void tearDown() {
        AuthSession.cerrarSesion();
    }

    @Test
    public void testCrearPacienteYTurnos() {
        Paciente p = new Paciente(1, "A-001", "Luna", "38451200", "Perro",
                "hembra", "OSDE Vet", "EN_REFUGIO", "2026-08-12");

        Turno t = new Turno(10, 1, "2026-12-10 09:30", "Vacunación", "CONFIRMADO");
        p.setTurnos(List.of(t));

        assertEquals("Luna", p.getNombre());
        assertEquals("38451200", p.getDni());
        assertEquals("OSDE Vet", p.getObraSocial());
        assertEquals("2026-08-12", p.getFechaAlta());
        assertEquals(1, p.getTurnos().size());
        assertEquals("Vacunación", p.getTurnos().get(0).getMotivo());
    }

    @Test
    public void testAuthSessionRolesYJwt() {
        Usuario admin = new Usuario(1, "Admin", "admin@sira.com", "admin");
        AuthSession.iniciarSesion("jwt.token.ejemplo", admin);

        assertTrue(AuthSession.isAutenticado());
        assertTrue(AuthSession.isAdmin());
        assertEquals("jwt.token.ejemplo", AuthSession.getToken());

        Usuario user = new Usuario(2, "User", "user@sira.com", "user");
        AuthSession.iniciarSesion("jwt.token.user", user);
        assertFalse(AuthSession.isAdmin());

        AuthSession.cerrarSesion();
        assertFalse(AuthSession.isAutenticado());
        assertNull(AuthSession.getToken());
    }
}
