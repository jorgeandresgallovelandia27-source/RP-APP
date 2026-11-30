package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.OrdenCita;
import com.royalprestige.agendamiento.model.enums.EstadoCita;
import org.springframework.data.jpa.repository.JpaRepository;
import java.time.LocalDate;
import java.util.List;

public interface OrdenCitaRepository extends JpaRepository<OrdenCita, Integer> {
    List<OrdenCita> findByExpertoAsignadoIdUsuarioAndFechaCitaBetweenOrderByFechaCitaAscHoraCitaAsc(
        Integer idExperto, LocalDate inicio, LocalDate fin
    );
    List<OrdenCita> findByDistribuidorCreadorIdUsuarioOrderByFechaCitaDescHoraCitaDesc(Integer idDistribuidor);
    List<OrdenCita> findByEstadoCitaOrderByFechaCitaAscHoraCitaAsc(EstadoCita estadoCita);
}
