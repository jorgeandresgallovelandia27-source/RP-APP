package com.royalprestige.agendamiento.model.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import com.royalprestige.agendamiento.model.enums.RangoUsuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "usuario")
public class Usuario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_usuario")
    private Integer idUsuario;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_distribucion", nullable = false)
    private Distribucion distribucion;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_jefe")
    @JsonIgnore
    private Usuario jefe;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_barrio_base")
    private Barrio barrioBase;

    @Column(name = "direccion_base", length = 255)
    private String direccionBase;

    @Column(name = "latitud_base", precision = 10, scale = 8)
    private BigDecimal latitudBase;

    @Column(name = "longitud_base", precision = 11, scale = 8)
    private BigDecimal longitudBase;

    @Column(name = "nombre_completo", nullable = false, length = 150)
    private String nombreCompleto;

    @Column(name = "username", nullable = false, unique = true, length = 80)
    private String username;

    @Column(name = "correo", nullable = false, unique = true, length = 150)
    private String correo;

    @Column(name = "celular", nullable = false, length = 30)
    private String celular;

    @JsonIgnore
    @Column(name = "password_hash", nullable = false, length = 255)
    private String passwordHash;

    @Enumerated(EnumType.STRING)
    @Column(name = "rol", nullable = false)
    private RolUsuario rol;

    @Enumerated(EnumType.STRING)
    @Column(name = "rango", nullable = false)
    private RangoUsuario rango = RangoUsuario.EXPERTO;

    @Column(name = "es_principal", nullable = false)
    private Boolean esPrincipal = false;

    @Column(name = "codigo_usuario", nullable = false, unique = true, length = 50)
    private String codigoUsuario;

    @Column(name = "activo", nullable = false)
    private Boolean activo = true;

    public Integer getIdUsuario() { return idUsuario; }
    public void setIdUsuario(Integer idUsuario) { this.idUsuario = idUsuario; }
    public Distribucion getDistribucion() { return distribucion; }
    public void setDistribucion(Distribucion distribucion) { this.distribucion = distribucion; }
    public Usuario getJefe() { return jefe; }
    public void setJefe(Usuario jefe) { this.jefe = jefe; }
    public Barrio getBarrioBase() { return barrioBase; }
    public void setBarrioBase(Barrio barrioBase) { this.barrioBase = barrioBase; }
    public String getDireccionBase() { return direccionBase; }
    public void setDireccionBase(String direccionBase) { this.direccionBase = direccionBase; }
    public BigDecimal getLatitudBase() { return latitudBase; }
    public void setLatitudBase(BigDecimal latitudBase) { this.latitudBase = latitudBase; }
    public BigDecimal getLongitudBase() { return longitudBase; }
    public void setLongitudBase(BigDecimal longitudBase) { this.longitudBase = longitudBase; }
    public String getNombreCompleto() { return nombreCompleto; }
    public void setNombreCompleto(String nombreCompleto) { this.nombreCompleto = nombreCompleto; }
    public String getUsername() { return username; }
    public void setUsername(String username) { this.username = username; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getCelular() { return celular; }
    public void setCelular(String celular) { this.celular = celular; }
    public String getPasswordHash() { return passwordHash; }
    public void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public RolUsuario getRol() { return rol; }
    public void setRol(RolUsuario rol) { this.rol = rol; }
    public RangoUsuario getRango() { return rango; }
    public void setRango(RangoUsuario rango) { this.rango = rango; }
    public Boolean getEsPrincipal() { return esPrincipal; }
    public void setEsPrincipal(Boolean esPrincipal) { this.esPrincipal = esPrincipal; }
    public String getCodigoUsuario() { return codigoUsuario; }
    public void setCodigoUsuario(String codigoUsuario) { this.codigoUsuario = codigoUsuario; }
    public Boolean getActivo() { return activo; }
    public void setActivo(Boolean activo) { this.activo = activo; }

    @Transient
    public Integer getIdJefe() { return jefe != null ? jefe.getIdUsuario() : null; }

    @Transient
    public String getNombreJefe() { return jefe != null ? jefe.getNombreCompleto() : null; }
}
