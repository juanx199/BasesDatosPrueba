package com.tutoud.model;

public class Recurso {
    private Integer idRecurso;
    private String urlDrive;
    private String nomArchivo;
    private Integer idMateria;
    private Integer idTutor;
    private Integer idAdmin;

    public Recurso() {

    }

    public Recurso(Integer idRecurso, String urlDrive, String nomArchivo,
            Integer idMateria, Integer idTutor, Integer idAdmin) {
        this.idRecurso = idRecurso;
        this.urlDrive = urlDrive;
        this.nomArchivo = nomArchivo;
        this.idMateria = idMateria;
        this.idTutor = idTutor;
        this.idAdmin = idAdmin;
    }

    public Integer getIdRecurso() {
        return idRecurso;
    }

    public void setIdRecurso(Integer idRecurso) {
        this.idRecurso = idRecurso;
    }

    public String getUrlDrive() {
        return urlDrive;
    }

    public void setUrlDrive(String urlDrive) {
        this.urlDrive = urlDrive;
    }

    public String getNomArchivo() {
        return nomArchivo;
    }

    public void setNomArchivo(String nomArchivo) {
        this.nomArchivo = nomArchivo;
    }

    public Integer getIdMateria() {
        return idMateria;
    }

    public void setIdMateria(Integer idMateria) {
        this.idMateria = idMateria;
    }

    public Integer getIdTutor() {
        return idTutor;
    }

    public void setIdTutor(Integer idTutor) {
        this.idTutor = idTutor;
    }

    public Integer getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(Integer idAdmin) {
        this.idAdmin = idAdmin;
    }

}
