package com.tutoud.model;

import java.time.LocalDate;
import java.time.LocalTime;

public class Horario {
    private Integer idHorario;
    private LocalDate fecha;
    private LocalTime horaInicio;
    private LocalTime horaFin;
    private Integer cupoMax;
    private Integer idTutor;
    private Integer idMateria;

    public Horario() {
    }

    public Horario(Integer idHorario, LocalDate fecha, LocalTime horaInicio,
                   LocalTime horaFin, Integer cupoMax, Integer idTutor, Integer idMateria) {
        this.idHorario = idHorario;
        this.fecha = fecha;
        this.horaInicio = horaInicio;
        this.horaFin = horaFin;
        this.cupoMax = cupoMax;
        this.idTutor = idTutor;
        this.idMateria = idMateria;
    }

    public Integer getIdHorario() {
        return idHorario;
    }

    public void setIdHorario(Integer idHorario) {
        this.idHorario = idHorario;
    }

    public LocalDate getFecha() {
        return fecha;
    }

    public void setFecha(LocalDate fecha) {
        this.fecha = fecha;
    }

    public LocalTime getHoraInicio() {
        return horaInicio;
    }

    public void setHoraInicio(LocalTime horaInicio) {
        this.horaInicio = horaInicio;
    }

    public LocalTime getHoraFin() {
        return horaFin;
    }

    public void setHoraFin(LocalTime horaFin) {
        this.horaFin = horaFin;
    }

    public Integer getCupoMax() {
        return cupoMax;
    }

    public void setCupoMax(Integer cupoMax) {
        this.cupoMax = cupoMax;
    }

    public Integer getIdTutor() {
        return idTutor;
    }

    public void setIdTutor(Integer idTutor) {
        this.idTutor = idTutor;
    }

    public Integer getIdMateria() {
        return idMateria;
    }

    public void setIdMateria(Integer idMateria) {
        this.idMateria = idMateria;
    }

    @Override
    public String toString() {
        return "Horario [idHorario=" + idHorario + ", fecha=" + fecha + ", horaInicio=" + horaInicio
                + ", horaFin=" + horaFin + ", cupoMax=" + cupoMax + ", idTutor=" + idTutor + ", idMateria=" + idMateria
                + "]";
    }
}
