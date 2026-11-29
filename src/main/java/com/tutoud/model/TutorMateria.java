package com.tutoud.model;

public class TutorMateria {
    private Integer idTutor;
    private Integer idMateria;

    public TutorMateria() {

    }

    public TutorMateria(Integer idTutor, Integer idMateria) {
        this.idTutor = idTutor;
        this.idMateria = idMateria;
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
}
