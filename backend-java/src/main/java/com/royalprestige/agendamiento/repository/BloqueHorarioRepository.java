package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.BloqueHorario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;
import java.util.Optional;

public interface BloqueHorarioRepository extends JpaRepository<BloqueHorario, Integer> {
    @Query("""
        SELECT b FROM BloqueHorario b
        WHERE b.horario.idHorario = :idHorario
          AND b.fecha = :fecha
          AND b.horaInicio < :horaFin
          AND b.horaFinEstimada > :horaInicio
    """)
    List<BloqueHorario> findCruces(
        @Param("idHorario") Integer idHorario,
        @Param("fecha") LocalDate fecha,
        @Param("horaInicio") LocalTime horaInicio,
        @Param("horaFin") LocalTime horaFin
    );

    List<BloqueHorario> findByHorarioIdHorarioAndFechaOrderByHoraInicioAsc(Integer idHorario, LocalDate fecha);
    Optional<BloqueHorario> findByOrdenCitaNumeroOrden(Integer numeroOrden);
}
