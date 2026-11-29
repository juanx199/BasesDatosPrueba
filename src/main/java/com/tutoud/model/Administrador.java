package com.tutoud.model;

public class Administrador {
    private Integer idAdmin;
    private Long codInstitucional;
    private String nombre;
    private String correo;
    private String contrasena;

    public Administrador() {

    }

    public Administrador(Integer idAdmin, Long codInstitucional, String nombre,
            String correo, String contrasena) {
        this.idAdmin = idAdmin;
        this.nombre = nombre;
        this.codInstitucional = codInstitucional;
        this.correo = correo;
        this.contrasena = contrasena;
    }

    public Integer getIdAdmin() {
        return idAdmin;
    }

    public void setIdAdmin(Integer idAdmin) {
        this.idAdmin = idAdmin;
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
