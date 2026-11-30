package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.Horario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface HorarioRepository extends JpaRepository<Horario, Integer> {
    Optional<Horario> findByExpertoIdUsuario(Integer idExperto);
}
