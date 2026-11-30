package com.royalprestige.agendamiento.controller;

import com.royalprestige.agendamiento.model.entity.Barrio;
import com.royalprestige.agendamiento.repository.BarrioRepository;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/api/barrios")
public class BarrioController {

    private final BarrioRepository barrioRepo;

    public BarrioController(BarrioRepository barrioRepo) {
        this.barrioRepo = barrioRepo;
    }

    @GetMapping
    public List<Barrio> listar(@RequestParam(required = false) String ciudad) {
        if (ciudad != null && !ciudad.isBlank()) {
            return barrioRepo.findByCiudadIgnoreCaseOrderByNombreBarrioAsc(ciudad);
        }
        return barrioRepo.findAll();
    }
}
