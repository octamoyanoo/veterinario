package com.sira.model;

import com.google.gson.annotations.SerializedName;

/**
 * Entidad secundaria: Turno o registro de atención veterinaria.
 */
public class Turno {
    private int id;

    @SerializedName("paciente_id")
    private int pacienteId;

    @SerializedName("usuario_id")
    private Integer usuarioId;

    private String fecha;
    private String motivo;
    private String estado;

    @SerializedName("paciente_nombre")
    private String pacienteNombre;

    @SerializedName("paciente_dni")
    private String pacienteDni;

    @SerializedName("paciente_especie")
    private String pacienteEspecie;

    public Turno() {
    }

    public Turno(int id, int pacienteId, String fecha, String motivo, String estado) {
        this.id = id;
        this.pacienteId = pacienteId;
        this.fecha = fecha;
        this.motivo = motivo;
        this.estado = estado;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public int getPacienteId() {
        return pacienteId;
    }

    public void setPacienteId(int pacienteId) {
        this.pacienteId = pacienteId;
    }

    public Integer getUsuarioId() {
        return usuarioId;
    }

    public void setUsuarioId(Integer usuarioId) {
        this.usuarioId = usuarioId;
    }

    public String getFecha() {
        return fecha;
    }

    public void setFecha(String fecha) {
        this.fecha = fecha;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getPacienteNombre() {
        return pacienteNombre;
    }

    public void setPacienteNombre(String pacienteNombre) {
        this.pacienteNombre = pacienteNombre;
    }

    public String getPacienteDni() {
        return pacienteDni;
    }

    public void setPacienteDni(String pacienteDni) {
        this.pacienteDni = pacienteDni;
    }

    public String getPacienteEspecie() {
        return pacienteEspecie;
    }

    public void setPacienteEspecie(String pacienteEspecie) {
        this.pacienteEspecie = pacienteEspecie;
    }
}
