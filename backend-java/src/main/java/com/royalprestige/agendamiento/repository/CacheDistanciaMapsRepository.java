package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.CacheDistanciaMaps;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface CacheDistanciaMapsRepository extends JpaRepository<CacheDistanciaMaps, Integer> {
    Optional<CacheDistanciaMaps> findByBarrioOrigenIdBarrioAndBarrioDestinoIdBarrio(Integer idOrigen, Integer idDestino);
}
