package com.tutoud.model;

public class Tutor {
    private Integer idTutor;
    private Long codInstitucional;
    private String nombre;
    private String correo;
    private String contrasena;

    public Tutor() {

    }

    public Tutor(Integer idTutor, Long codInstitucional, String nombre,
            String correo, String contrasena) {
        this.idTutor = idTutor;
        this.codInstitucional = codInstitucional;
        this.nombre = nombre;
        this.correo = correo;
        this.contrasena = contrasena;
    }

    public Integer getIdTutor() {
        return idTutor;
    }

    public void setIdTutor(Integer idTutor) {
        this.idTutor = idTutor;
    }

    public Long getCodInstitucional() {
        return codInstitucional;
    }

    public void setCodInstitucional(Long codInstitucional) {
        this.codInstitucional = codInstitucional;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }
}
