package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.Barrio;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface BarrioRepository extends JpaRepository<Barrio, Integer> {
    List<Barrio> findByCiudadIgnoreCaseOrderByNombreBarrioAsc(String ciudad);
}
