package com.royalprestige.agendamiento.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "distribucion")
public class Distribucion {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_distribucion")
    private Integer idDistribucion;

    @Column(name = "nombre_distribucion", nullable = false, length = 150)
    private String nombreDistribucion;

    @Column(name = "direccion_oficina", nullable = false, length = 255)
    private String direccionOficina;

    @Column(name = "telefono_contacto", nullable = false, length = 30)
    private String telefonoContacto;

    @Column(name = "correo_contacto", nullable = false, length = 150)
    private String correoContacto;

    public Integer getIdDistribucion() { return idDistribucion; }
    public void setIdDistribucion(Integer idDistribucion) { this.idDistribucion = idDistribucion; }
    public String getNombreDistribucion() { return nombreDistribucion; }
    public void setNombreDistribucion(String nombreDistribucion) { this.nombreDistribucion = nombreDistribucion; }
    public String getDireccionOficina() { return direccionOficina; }
    public void setDireccionOficina(String direccionOficina) { this.direccionOficina = direccionOficina; }
    public String getTelefonoContacto() { return telefonoContacto; }
    public void setTelefonoContacto(String telefonoContacto) { this.telefonoContacto = telefonoContacto; }
    public String getCorreoContacto() { return correoContacto; }
    public void setCorreoContacto(String correoContacto) { this.correoContacto = correoContacto; }
}
