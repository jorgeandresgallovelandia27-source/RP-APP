package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.RegistroRechazo;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface RegistroRechazoRepository extends JpaRepository<RegistroRechazo, Integer> {
    List<RegistroRechazo> findByOrdenCitaNumeroOrdenOrderByFechaHoraRechazoDesc(Integer numeroOrden);
    List<RegistroRechazo> findAllByOrderByFechaHoraRechazoDesc();
    boolean existsByOrdenCitaNumeroOrdenAndExpertoIdUsuario(Integer numeroOrden, Integer idExperto);
}
