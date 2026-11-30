package com.royalprestige.agendamiento.model.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;

@Entity
@Table(name = "barrio")
public class Barrio {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_barrio")
    private Integer idBarrio;

    @Column(name = "nombre_barrio", nullable = false, length = 120)
    private String nombreBarrio;

    @Column(name = "ciudad", nullable = false, length = 100)
    private String ciudad;

    @Column(name = "localidad_o_zona", nullable = false, length = 100)
    private String localidadOZona;

    @Column(name = "latitud", nullable = false, precision = 10, scale = 8)
    private BigDecimal latitud;

    @Column(name = "longitud", nullable = false, precision = 11, scale = 8)
    private BigDecimal longitud;

    public Integer getIdBarrio() { return idBarrio; }
    public void setIdBarrio(Integer idBarrio) { this.idBarrio = idBarrio; }
    public String getNombreBarrio() { return nombreBarrio; }
    public void setNombreBarrio(String nombreBarrio) { this.nombreBarrio = nombreBarrio; }
    public String getCiudad() { return ciudad; }
    public void setCiudad(String ciudad) { this.ciudad = ciudad; }
    public String getLocalidadOZona() { return localidadOZona; }
    public void setLocalidadOZona(String localidadOZona) { this.localidadOZona = localidadOZona; }
    public BigDecimal getLatitud() { return latitud; }
    public void setLatitud(BigDecimal latitud) { this.latitud = latitud; }
    public BigDecimal getLongitud() { return longitud; }
    public void setLongitud(BigDecimal longitud) { this.longitud = longitud; }
}
