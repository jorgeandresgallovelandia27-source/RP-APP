package com.royalprestige.agendamiento.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "cache_distancia_maps")
public class CacheDistanciaMaps {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_cache")
    private Integer idCache;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_barrio_origen", nullable = false)
    private Barrio barrioOrigen;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_barrio_destino", nullable = false)
    private Barrio barrioDestino;

    @Column(name = "distancia_metros", nullable = false)
    private Integer distanciaMetros;

    @Column(name = "duracion_trafico_seg", nullable = false)
    private Integer duracionTraficoSeg;

    public Integer getIdCache() { return idCache; }
    public void setIdCache(Integer idCache) { this.idCache = idCache; }
    public Barrio getBarrioOrigen() { return barrioOrigen; }
    public void setBarrioOrigen(Barrio barrioOrigen) { this.barrioOrigen = barrioOrigen; }
    public Barrio getBarrioDestino() { return barrioDestino; }
    public void setBarrioDestino(Barrio barrioDestino) { this.barrioDestino = barrioDestino; }
    public Integer getDistanciaMetros() { return distanciaMetros; }
    public void setDistanciaMetros(Integer distanciaMetros) { this.distanciaMetros = distanciaMetros; }
    public Integer getDuracionTraficoSeg() { return duracionTraficoSeg; }
    public void setDuracionTraficoSeg(Integer duracionTraficoSeg) { this.duracionTraficoSeg = duracionTraficoSeg; }
}
