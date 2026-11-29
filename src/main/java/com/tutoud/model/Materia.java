package com.tutoud.model;

public class Materia {

    private Integer idMateria;
    private String nomMateria;

    public Materia() {
    }

    public Materia(Integer idMateria, String nomMateria) {
        this.idMateria = idMateria;
        this.nomMateria = nomMateria;
    }

    public Integer getIdMateria() {
        return idMateria;
    }

    public void setIdMateria(Integer idMateria) {
        this.idMateria = idMateria;
    }

    public String getNomMateria() {
        return nomMateria;
    }

    public void setNomMateria(String nomMateria) {
        this.nomMateria = nomMateria;
    }
}
