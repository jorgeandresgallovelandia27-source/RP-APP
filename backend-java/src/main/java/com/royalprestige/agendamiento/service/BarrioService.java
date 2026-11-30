package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.model.entity.Barrio;
import com.royalprestige.agendamiento.repository.BarrioRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;

@Service
public class BarrioService {

    private final BarrioRepository barrioRepo;

    public BarrioService(BarrioRepository barrioRepo) {
        this.barrioRepo = barrioRepo;
    }

    @Transactional
    public Barrio resolverOCrear(
            Integer idBarrioExistente,
            String nombreBarrio,
            String ciudad,
            String zona,
            BigDecimal latitud,
            BigDecimal longitud) {
        if (idBarrioExistente != null) {
            return barrioRepo.findById(idBarrioExistente)
                .orElseThrow(() -> new IllegalArgumentException("Barrio no encontrado"));
        }

        String nom = (nombreBarrio != null && !nombreBarrio.isBlank()) ? nombreBarrio.trim() : "Zona General";
        String ciu = (ciudad != null && !ciudad.isBlank()) ? ciudad.trim() : "Bogotá";
        String zon = (zona != null && !zona.isBlank()) ? zona.trim() : nom;

        return barrioRepo.findFirstByNombreBarrioIgnoreCaseAndCiudadIgnoreCase(nom, ciu)
            .orElseGet(() -> {
                Barrio b = new Barrio();
                b.setNombreBarrio(nom);
                b.setCiudad(ciu);
                b.setLocalidadOZona(zon);
                b.setLatitud(latitud != null ? latitud : new BigDecimal("4.65000000"));
                b.setLongitud(longitud != null ? longitud : new BigDecimal("-74.06000000"));
                return barrioRepo.save(b);
            });
    }
}
