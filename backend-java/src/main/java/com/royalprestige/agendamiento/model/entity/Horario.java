package com.royalprestige.agendamiento.model.entity;

import jakarta.persistence.*;

@Entity
@Table(name = "horario")
public class Horario {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id_horario")
    private Integer idHorario;

    @OneToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "id_experto", nullable = false, unique = true)
    private Usuario experto;

    public Integer getIdHorario() { return idHorario; }
    public void setIdHorario(Integer idHorario) { this.idHorario = idHorario; }
    public Usuario getExperto() { return experto; }
    public void setExperto(Usuario experto) { this.experto = experto; }
}
