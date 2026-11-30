package com.royalprestige.agendamiento.controller;

import com.royalprestige.agendamiento.dto.*;
import com.royalprestige.agendamiento.model.entity.OrdenCita;
import com.royalprestige.agendamiento.model.entity.RegistroRechazo;
import com.royalprestige.agendamiento.model.entity.Usuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import com.royalprestige.agendamiento.repository.RegistroRechazoRepository;
import com.royalprestige.agendamiento.repository.UsuarioRepository;
import com.royalprestige.agendamiento.service.OrdenCitaService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;

@RestController
@RequestMapping("/api/citas")
public class CitaController {

    private final OrdenCitaService citaService;
    private final UsuarioRepository usuarioRepo;
    private final RegistroRechazoRepository rechazoRepo;

    public CitaController(
            OrdenCitaService citaService,
            UsuarioRepository usuarioRepo,
            RegistroRechazoRepository rechazoRepo) {
        this.citaService = citaService;
        this.usuarioRepo = usuarioRepo;
        this.rechazoRepo = rechazoRepo;
    }

    @PostMapping
    public OrdenCita crear(@Valid @RequestBody CrearCitaRequest req, Authentication auth) {
        return citaService.agendarCita((Integer) auth.getPrincipal(), req);
    }

    @GetMapping("/agenda")
    public List<OrdenCita> miAgenda(
            @RequestParam LocalDate inicio,
            @RequestParam LocalDate fin,
            Authentication auth) {
        return citaService.agendaExperto((Integer) auth.getPrincipal(), inicio, fin);
    }

    @GetMapping("/experto/{idExperto}/agenda")
    public List<OrdenCita> agendaDeExperto(
            @PathVariable Integer idExperto,
            @RequestParam LocalDate inicio,
            @RequestParam LocalDate fin,
            Authentication auth) {
        Usuario solicitante = usuarioRepo.findById((Integer) auth.getPrincipal())
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (solicitante.getRol() != RolUsuario.DISTRIBUIDOR) {
            throw new SecurityException("Solo distribuidores pueden consultar agendas de su equipo.");
        }
        return citaService.agendaExperto(idExperto, inicio, fin);
    }

    @PutMapping("/{numeroOrden}/aceptar")
    public OrdenCita aceptar(@PathVariable Integer numeroOrden, Authentication auth) {
        return citaService.aceptarCita(numeroOrden, (Integer) auth.getPrincipal());
    }

    @PutMapping("/{numeroOrden}/reprogramar")
    public OrdenCita reprogramar(@PathVariable Integer numeroOrden, @Valid @RequestBody ReprogramarCitaRequest req) {
        return citaService.reprogramar(numeroOrden, req);
    }

    @PutMapping("/{numeroOrden}/cancelar")
    public OrdenCita cancelar(@PathVariable Integer numeroOrden) {
        return citaService.cancelar(numeroOrden);
    }

    @PostMapping("/{numeroOrden}/cierre")
    public OrdenCita cierre(@PathVariable Integer numeroOrden, @Valid @RequestBody CierreCitaRequest req) {
        return citaService.registrarCierre(numeroOrden, req);
    }

    @PostMapping("/{numeroOrden}/rechazar")
    public OrdenCita rechazar(
            @PathVariable Integer numeroOrden,
            @Valid @RequestBody RechazoCitaRequest req,
            Authentication auth) {
        return citaService.rechazarYReasignar(numeroOrden, (Integer) auth.getPrincipal(), req);
    }

    @GetMapping("/rechazadas")
    public List<OrdenCita> rechazadas() {
        return citaService.pendientesReasignacion();
    }

    @GetMapping("/rechazos-historial")
    public List<RegistroRechazo> historialRechazos() {
        return rechazoRepo.findAllByOrderByFechaHoraRechazoDesc();
    }
}
