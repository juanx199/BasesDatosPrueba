package com.tutoud.model;

import java.time.LocalDateTime;

public class Reserva {
    private Integer idReserva;
    private LocalDateTime fechaTransaccion;
    private Integer idEstudiante;
    private Integer idHorario;

    public Reserva() {
    }

    public Reserva(Integer idReserva, LocalDateTime fechaTransaccion,
                   Integer idEstudiante, Integer idHorario) {
        this.idReserva = idReserva;
        this.fechaTransaccion = fechaTransaccion;
        this.idEstudiante = idEstudiante;
        this.idHorario = idHorario;
    }

    public Integer getIdReserva() {
        return idReserva;
    }

    public void setIdReserva(Integer idReserva) {
        this.idReserva = idReserva;
    }

    public LocalDateTime getFechaTransaccion() {
        return fechaTransaccion;
    }

    public void setFechaTransaccion(LocalDateTime fechaTransaccion) {
        this.fechaTransaccion = fechaTransaccion;
    }

    public Integer getIdEstudiante() {
        return idEstudiante;
    }

    public void setIdEstudiante(Integer idEstudiante) {
        this.idEstudiante = idEstudiante;
    }

    public Integer getIdHorario() {
        return idHorario;
    }

    public void setIdHorario(Integer idHorario) {
        this.idHorario = idHorario;
    }

    @Override
    public String toString() {
        return "Reserva [idReserva=" + idReserva + ", fechaTransaccion=" + fechaTransaccion
                + ", idEstudiante=" + idEstudiante + ", idHorario=" + idHorario + "]";
    }
}
