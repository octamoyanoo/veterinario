package com.sira.model;

import com.google.gson.annotations.SerializedName;

import java.util.ArrayList;
import java.util.List;

/**
 * Entidad principal: Paciente de la Veterinaria.
 */
public class Paciente {
    private int id;
    private String codigo;
    private String nombre;
    private String dni;
    private String especie;
    private String sexo;

    @SerializedName("obra_social")
    private String obraSocial;

    private String estado;

    @SerializedName("fecha_alta")
    private String fechaAlta;

    private List<Turno> turnos = new ArrayList<>();

    public Paciente() {
    }

    public Paciente(int id, String codigo, String nombre, String dni, String especie,
                    String sexo, String obraSocial, String estado, String fechaAlta) {
        this.id = id;
        this.codigo = codigo;
        this.nombre = nombre;
        this.dni = dni;
        this.especie = especie;
        this.sexo = sexo;
        this.obraSocial = obraSocial;
        this.estado = estado;
        this.fechaAlta = fechaAlta;
    }

    public int getId() {
        return id;
    }

    public void setId(int id) {
        this.id = id;
    }

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDni() {
        return dni;
    }

    public void setDni(String dni) {
        this.dni = dni;
    }

    public String getEspecie() {
        return especie;
    }

    public void setEspecie(String especie) {
        this.especie = especie;
    }

    public String getSexo() {
        return sexo;
    }

    public void setSexo(String sexo) {
        this.sexo = sexo;
    }

    public String getObraSocial() {
        return obraSocial;
    }

    public void setObraSocial(String obraSocial) {
        this.obraSocial = obraSocial;
    }

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getFechaAlta() {
        return fechaAlta;
    }

    public void setFechaAlta(String fechaAlta) {
        this.fechaAlta = fechaAlta;
    }

    public List<Turno> getTurnos() {
        return turnos;
    }

    public void setTurnos(List<Turno> turnos) {
        this.turnos = turnos != null ? turnos : new ArrayList<>();
    }

    @Override
    public String toString() {
        return nombre + " (DNI/Cod: " + dni + ")";
    }
}
