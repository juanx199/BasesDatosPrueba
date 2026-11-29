package com.tutoud.model;

public class Estudiante {

    private Integer idEstudiante;
    private String nombre;
    private Long codInstitucional;
    private String correo;
    private String contrasena;

    public Estudiante() {
    }

    public Estudiante(Integer idEstudiante, String nombre, Long codInstitucional,
            String correo, String contrasena) {
        this.idEstudiante = idEstudiante;
        this.nombre = nombre;
        this.codInstitucional = codInstitucional;
        this.correo = correo;
        this.contrasena = contrasena;
    }

    public Integer getIdEstudiante() {
        return idEstudiante;
    }

    public void setIdEstudiante(Integer idEstudiante) {
        this.idEstudiante = idEstudiante;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public Long getCodInstitucional() {
        return codInstitucional;
    }

    public void setCodInstitucional(Long codInstitucional) {
        this.codInstitucional = codInstitucional;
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
