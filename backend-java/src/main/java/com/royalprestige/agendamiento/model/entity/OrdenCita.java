package com.royalprestige.agendamiento.model.entity;

import com.royalprestige.agendamiento.model.enums.*;
import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Entity
@Table(name = "orden_cita")
public class OrdenCita {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "numero_orden")
    private Integer numeroOrden;

    @Column(name = "fecha_cita", nullable = false)
    private LocalDate fechaCita;

    @Column(name = "hora_cita", nullable = false)
    private LocalTime horaCita;

    @Column(name = "duracion_estimada_horas", nullable = false)
    private Integer duracionEstimadaHoras = 4;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo_demostracion", nullable = false)
    private TipoDemostracion tipoDemostracion;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_cita", nullable = false)
    private EstadoCita estadoCita = EstadoCita.PENDIENTE_ASIGNACION;

    @Column(name = "observaciones_perfil_cliente", columnDefinition = "TEXT")
    private String observacionesPerfilCliente;

    @Column(name = "nombre_emprendedor_novato", length = 150)
    private String nombreEmprendedorNovato;

    @Column(name = "celular_emprendedor_novato", length = 30)
    private String celularEmprendedorNovato;

    @Column(name = "codigo_emprendedor_novato", length = 50)
    private String codigoEmprendedorNovato;

    @Column(name = "es_compartida", nullable = false)
    private Boolean esCompartida = false;

    @Column(name = "es_acompanamiento", nullable = false)
    private Boolean esAcompanamiento = false;

    @Enumerated(EnumType.STRING)
    @Column(name = "estado_ingredientes")
    private EstadoIngredientes estadoIngredientes;

    @Column(name = "tipo_comida", length = 100)
    private String tipoComida;

    @Column(name = "numero_personas")
    private Integer numeroPersonas;

    @Column(name = "cita_por", length = 120)
    private String citaPor;

    @Column(name = "referido", length = 150)
    private String referido;

    @Column(name = "visto_bueno", length = 120)
    private String vistoBueno;

    @Enumerated(EnumType.STRING)
    @Column(name = "codigo_resultado")
    private CodigoResultado codigoResultado;

    @Column(name = "abrepuertas")
    private Boolean abrepuertas;

    @Column(name = "firma_cliente")
    private Boolean firmaCliente;

    @Column(name = "firma_imagen_base64", columnDefinition = "LONGTEXT")
    private String firmaImagenBase64;

    @Column(name = "auxilio", precision = 12, scale = 2)
    private BigDecimal auxilio;

    @Column(name = "fecha_cierre")
    private LocalDate fechaCierre;

    @Column(name = "distancia_asignacion_metros")
    private Integer distanciaAsignacionMetros;

    @Column(name = "tiempo_traslado_seg")
    private Integer tiempoTrasladoSeg;

    @ManyToOne(fetch = FetchType.EAGER, cascade = CascadeType.ALL)
    @JoinColumn(name = "id_datos_cliente", nullable = false)
    private DatosCliente datosCliente;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_experto_asignado")
    private Usuario expertoAsignado;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_distribuidor_creador")
    private Usuario distribuidorCreador;

    public Integer getNumeroOrden() { return numeroOrden; }
    public void setNumeroOrden(Integer numeroOrden) { this.numeroOrden = numeroOrden; }
    public LocalDate getFechaCita() { return fechaCita; }
    public void setFechaCita(LocalDate fechaCita) { this.fechaCita = fechaCita; }
    public LocalTime getHoraCita() { return horaCita; }
    public void setHoraCita(LocalTime horaCita) { this.horaCita = horaCita; }
    public Integer getDuracionEstimadaHoras() { return duracionEstimadaHoras; }
    public void setDuracionEstimadaHoras(Integer duracionEstimadaHoras) { this.duracionEstimadaHoras = duracionEstimadaHoras; }
    public TipoDemostracion getTipoDemostracion() { return tipoDemostracion; }
    public void setTipoDemostracion(TipoDemostracion tipoDemostracion) { this.tipoDemostracion = tipoDemostracion; }
    public EstadoCita getEstadoCita() { return estadoCita; }
    public void setEstadoCita(EstadoCita estadoCita) { this.estadoCita = estadoCita; }
    public String getObservacionesPerfilCliente() { return observacionesPerfilCliente; }
    public void setObservacionesPerfilCliente(String observacionesPerfilCliente) { this.observacionesPerfilCliente = observacionesPerfilCliente; }
    public String getNombreEmprendedorNovato() { return nombreEmprendedorNovato; }
    public void setNombreEmprendedorNovato(String nombreEmprendedorNovato) { this.nombreEmprendedorNovato = nombreEmprendedorNovato; }
    public String getCelularEmprendedorNovato() { return celularEmprendedorNovato; }
    public void setCelularEmprendedorNovato(String celularEmprendedorNovato) { this.celularEmprendedorNovato = celularEmprendedorNovato; }
    public String getCodigoEmprendedorNovato() { return codigoEmprendedorNovato; }
    public void setCodigoEmprendedorNovato(String codigoEmprendedorNovato) { this.codigoEmprendedorNovato = codigoEmprendedorNovato; }
    public Boolean getEsCompartida() { return esCompartida; }
    public void setEsCompartida(Boolean esCompartida) { this.esCompartida = esCompartida; }
    public Boolean getEsAcompanamiento() { return esAcompanamiento; }
    public void setEsAcompanamiento(Boolean esAcompanamiento) { this.esAcompanamiento = esAcompanamiento; }
    public EstadoIngredientes getEstadoIngredientes() { return estadoIngredientes; }
    public void setEstadoIngredientes(EstadoIngredientes estadoIngredientes) { this.estadoIngredientes = estadoIngredientes; }
    public String getTipoComida() { return tipoComida; }
    public void setTipoComida(String tipoComida) { this.tipoComida = tipoComida; }
    public Integer getNumeroPersonas() { return numeroPersonas; }
    public void setNumeroPersonas(Integer numeroPersonas) { this.numeroPersonas = numeroPersonas; }
    public String getCitaPor() { return citaPor; }
    public void setCitaPor(String citaPor) { this.citaPor = citaPor; }
    public String getReferido() { return referido; }
    public void setReferido(String referido) { this.referido = referido; }
    public String getVistoBueno() { return vistoBueno; }
    public void setVistoBueno(String vistoBueno) { this.vistoBueno = vistoBueno; }
    public CodigoResultado getCodigoResultado() { return codigoResultado; }
    public void setCodigoResultado(CodigoResultado codigoResultado) { this.codigoResultado = codigoResultado; }
    public Boolean getAbrepuertas() { return abrepuertas; }
    public void setAbrepuertas(Boolean abrepuertas) { this.abrepuertas = abrepuertas; }
    public Boolean getFirmaCliente() { return firmaCliente; }
    public void setFirmaCliente(Boolean firmaCliente) { this.firmaCliente = firmaCliente; }
    public String getFirmaImagenBase64() { return firmaImagenBase64; }
    public void setFirmaImagenBase64(String firmaImagenBase64) { this.firmaImagenBase64 = firmaImagenBase64; }
    public BigDecimal getAuxilio() { return auxilio; }
    public void setAuxilio(BigDecimal auxilio) { this.auxilio = auxilio; }
    public LocalDate getFechaCierre() { return fechaCierre; }
    public void setFechaCierre(LocalDate fechaCierre) { this.fechaCierre = fechaCierre; }
    public Integer getDistanciaAsignacionMetros() { return distanciaAsignacionMetros; }
    public void setDistanciaAsignacionMetros(Integer distanciaAsignacionMetros) { this.distanciaAsignacionMetros = distanciaAsignacionMetros; }
    public Integer getTiempoTrasladoSeg() { return tiempoTrasladoSeg; }
    public void setTiempoTrasladoSeg(Integer tiempoTrasladoSeg) { this.tiempoTrasladoSeg = tiempoTrasladoSeg; }
    public DatosCliente getDatosCliente() { return datosCliente; }
    public void setDatosCliente(DatosCliente datosCliente) { this.datosCliente = datosCliente; }
    public Usuario getExpertoAsignado() { return expertoAsignado; }
    public void setExpertoAsignado(Usuario expertoAsignado) { this.expertoAsignado = expertoAsignado; }
    public Usuario getDistribuidorCreador() { return distribuidorCreador; }
    public void setDistribuidorCreador(Usuario distribuidorCreador) { this.distribuidorCreador = distribuidorCreador; }
}
