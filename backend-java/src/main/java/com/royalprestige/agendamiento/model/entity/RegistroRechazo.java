package com.royalprestige.agendamiento.model.entity;

import com.royalprestige.agendamiento.model.enums.MotivoRechazo;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "registro_rechazo")
public class RegistroRechazo {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_rechazo")
    private Integer idRechazo;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "numero_orden", nullable = false)
    private OrdenCita ordenCita;

    @ManyToOne(fetch = FetchType.EAGER)
    @JoinColumn(name = "id_experto", nullable = false)
    private Usuario experto;

    @Column(name = "fecha_hora_rechazo", nullable = false)
    private LocalDateTime fechaHoraRechazo = LocalDateTime.now();

    @Enumerated(EnumType.STRING)
    @Column(name = "motivo", nullable = false)
    private MotivoRechazo motivo;

    @Column(name = "detalle_otro_motivo", length = 255)
    private String detalleOtroMotivo;

    public Integer getIdRechazo() { return idRechazo; }
    public void setIdRechazo(Integer idRechazo) { this.idRechazo = idRechazo; }
    public OrdenCita getOrdenCita() { return ordenCita; }
    public void setOrdenCita(OrdenCita ordenCita) { this.ordenCita = ordenCita; }
    public Usuario getExperto() { return experto; }
    public void setExperto(Usuario experto) { this.experto = experto; }
    public LocalDateTime getFechaHoraRechazo() { return fechaHoraRechazo; }
    public void setFechaHoraRechazo(LocalDateTime fechaHoraRechazo) { this.fechaHoraRechazo = fechaHoraRechazo; }
    public MotivoRechazo getMotivo() { return motivo; }
    public void setMotivo(MotivoRechazo motivo) { this.motivo = motivo; }
    public String getDetalleOtroMotivo() { return detalleOtroMotivo; }
    public void setDetalleOtroMotivo(String detalleOtroMotivo) { this.detalleOtroMotivo = detalleOtroMotivo; }
}
