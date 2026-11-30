package com.royalprestige.agendamiento.controller;

import com.royalprestige.agendamiento.dto.CambiarPasswordRequest;
import com.royalprestige.agendamiento.dto.CambiarRangoAscensoRequest;
import com.royalprestige.agendamiento.dto.CrearUsuarioRequest;
import com.royalprestige.agendamiento.model.entity.Barrio;
import com.royalprestige.agendamiento.model.entity.OrdenCita;
import com.royalprestige.agendamiento.model.entity.Usuario;
import com.royalprestige.agendamiento.model.enums.EstadoCita;
import com.royalprestige.agendamiento.model.enums.RangoUsuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import com.royalprestige.agendamiento.repository.OrdenCitaRepository;
import com.royalprestige.agendamiento.repository.UsuarioRepository;
import com.royalprestige.agendamiento.service.BarrioService;
import com.royalprestige.agendamiento.service.HorarioService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final UsuarioRepository usuarioRepo;
    private final BarrioService barrioService;
    private final PasswordEncoder passwordEncoder;
    private final HorarioService horarioService;
    private final OrdenCitaRepository citaRepo;

    public UsuarioController(
            UsuarioRepository usuarioRepo,
            BarrioService barrioService,
            PasswordEncoder passwordEncoder,
            HorarioService horarioService,
            OrdenCitaRepository citaRepo) {
        this.usuarioRepo = usuarioRepo;
        this.barrioService = barrioService;
        this.passwordEncoder = passwordEncoder;
        this.horarioService = horarioService;
        this.citaRepo = citaRepo;
    }

    @GetMapping("/mi-equipo")
    public List<Usuario> miEquipo(Authentication auth) {
        Usuario actual = usuarioRepo.findById((Integer) auth.getPrincipal())
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (actual.getRol() != RolUsuario.DISTRIBUIDOR) {
            throw new SecurityException("Solo los distribuidores pueden ver su equipo.");
        }
        if (Boolean.TRUE.equals(actual.getEsPrincipal())) {
            return usuarioRepo.findByDistribucionIdDistribucionAndActivoTrueOrderByRolAscNombreCompletoAsc(
                actual.getDistribucion().getIdDistribucion()
            );
        }
        return usuarioRepo.findByJefeIdUsuarioAndActivoTrueOrderByNombreCompletoAsc(actual.getIdUsuario());
    }

    @PostMapping
    public Usuario crear(@Valid @RequestBody CrearUsuarioRequest req, Authentication auth) {
        Usuario creador = usuarioRepo.findById((Integer) auth.getPrincipal())
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (creador.getRol() != RolUsuario.DISTRIBUIDOR) {
            throw new SecurityException("Solo un distribuidor puede crear usuarios.");
        }
        if (req.rol() == RolUsuario.DISTRIBUIDOR && !Boolean.TRUE.equals(creador.getEsPrincipal())) {
            throw new SecurityException("Solo el distribuidor principal puede crear otros distribuidores.");
        }
        if (usuarioRepo.findByUsernameIgnoreCase(req.username().trim()).isPresent()) {
            throw new IllegalArgumentException("Ese nombre de usuario ya existe.");
        }

        Barrio barrio = barrioService.resolverOCrear(
            req.idBarrioBase(), req.nombreBarrio(), req.ciudad(), req.zona(), req.latitud(), req.longitud()
        );

        Usuario nuevo = new Usuario();
        nuevo.setDistribucion(creador.getDistribucion());
        nuevo.setJefe(creador);
        nuevo.setBarrioBase(barrio);
        nuevo.setDireccionBase(req.direccionBase() != null ? req.direccionBase().trim() : barrio.getNombreBarrio());
        nuevo.setLatitudBase(req.latitud() != null ? req.latitud() : barrio.getLatitud());
        nuevo.setLongitudBase(req.longitud() != null ? req.longitud() : barrio.getLongitud());
        nuevo.setNombreCompleto(req.nombreCompleto().trim());
        nuevo.setUsername(req.username().trim());
        nuevo.setCorreo(req.correo().trim());
        nuevo.setCelular(req.celular().trim());
        nuevo.setPasswordHash(passwordEncoder.encode(req.password()));
        nuevo.setRol(req.rol());
        nuevo.setRango(req.rango() != null ? req.rango() :
            (req.rol() == RolUsuario.EXPERTO ? RangoUsuario.EXPERTO : RangoUsuario.DISTRIBUIDOR_JUNIOR));
        nuevo.setEsPrincipal(false);
        nuevo.setActivo(true);
        nuevo.setCodigoUsuario((req.rol() == RolUsuario.EXPERTO ? "EXP-" : "DIST-")
            + UUID.randomUUID().toString().substring(0, 6).toUpperCase());

        Usuario guardado = usuarioRepo.save(nuevo);
        horarioService.obtenerOCrearHorario(guardado);
        return guardado;
    }

    @PutMapping("/{idUsuario}/ascenso")
    public Usuario cambiarRangoOAscender(
            @PathVariable Integer idUsuario,
            @Valid @RequestBody CambiarRangoAscensoRequest req,
            Authentication auth) {
        Usuario principal = usuarioRepo.findById((Integer) auth.getPrincipal())
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        if (!Boolean.TRUE.equals(principal.getEsPrincipal())) {
            throw new SecurityException("Solo el distribuidor principal puede ascender expertos o modificar rangos.");
        }

        Usuario objetivo = usuarioRepo.findById(idUsuario)
            .orElseThrow(() -> new IllegalArgumentException("Usuario objetivo no encontrado"));
        if (Boolean.TRUE.equals(objetivo.getEsPrincipal())) {
            throw new IllegalStateException("No se puede degradar al distribuidor principal.");
        }

        objetivo.setRol(req.nuevoRol());
        objetivo.setRango(req.nuevoRango());
        return usuarioRepo.save(objetivo);
    }

    @PutMapping("/{idUsuario}/password")
    public Map<String, String> cambiarPassword(
            @PathVariable Integer idUsuario,
            @Valid @RequestBody CambiarPasswordRequest req,
            Authentication auth) {
        Usuario solicitante = usuarioRepo.findById((Integer) auth.getPrincipal())
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Usuario objetivo = usuarioRepo.findById(idUsuario)
            .orElseThrow(() -> new IllegalArgumentException("Usuario objetivo no encontrado"));

        boolean esMismoUsuario = solicitante.getIdUsuario().equals(objetivo.getIdUsuario());
        boolean esPrincipal = Boolean.TRUE.equals(solicitante.getEsPrincipal());
        boolean esSuJefe = solicitante.getRol() == RolUsuario.DISTRIBUIDOR
            && objetivo.getJefe() != null
            && objetivo.getJefe().getIdUsuario().equals(solicitante.getIdUsuario());

        if (!esMismoUsuario && !esPrincipal && !esSuJefe) {
            throw new SecurityException("No tienes permiso para cambiar la contraseña de este usuario.");
        }

        objetivo.setPasswordHash(passwordEncoder.encode(req.nuevaPassword().trim()));
        usuarioRepo.save(objetivo);
        return Map.of("mensaje", "Contraseña actualizada correctamente.");
    }

    @DeleteMapping("/{idUsuario}")
    @Transactional
    public Map<String, String> eliminarUsuario(
            @PathVariable Integer idUsuario,
            Authentication auth) {
        Usuario solicitante = usuarioRepo.findById((Integer) auth.getPrincipal())
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Usuario objetivo = usuarioRepo.findById(idUsuario)
            .orElseThrow(() -> new IllegalArgumentException("Usuario a eliminar no encontrado"));

        if (solicitante.getRol() != RolUsuario.DISTRIBUIDOR) {
            throw new SecurityException("Solo los distribuidores pueden eliminar integrantes.");
        }
        if (Boolean.TRUE.equals(objetivo.getEsPrincipal()) || solicitante.getIdUsuario().equals(objetivo.getIdUsuario())) {
            throw new IllegalStateException("No se puede eliminar al distribuidor principal ni a tu propio usuario.");
        }

        boolean esPrincipal = Boolean.TRUE.equals(solicitante.getEsPrincipal());
        boolean esSuJefe = objetivo.getJefe() != null
            && objetivo.getJefe().getIdUsuario().equals(solicitante.getIdUsuario())
            && objetivo.getRol() == RolUsuario.EXPERTO;

        if (!esPrincipal && !esSuJefe) {
            throw new SecurityException("Solo puedes eliminar a los expertos que están a tu cargo.");
        }

        // Liberar citas futuras asignadas o aceptadas para no perder clientes ni romper historial
        List<OrdenCita> citasActivas = citaRepo
            .findByExpertoAsignadoIdUsuarioAndFechaCitaBetweenOrderByFechaCitaAscHoraCitaAsc(
                objetivo.getIdUsuario(), LocalDate.now(), LocalDate.now().plusYears(2)
            );
        for (OrdenCita cita : citasActivas) {
            if (cita.getEstadoCita() == EstadoCita.ASIGNADA || cita.getEstadoCita() == EstadoCita.ACEPTADA) {
                horarioService.liberarBloquePorOrden(cita.getNumeroOrden());
                cita.setExpertoAsignado(null);
                cita.setEstadoCita(EstadoCita.RECHAZADA_EN_REASIGNACION);
                citaRepo.save(cita);
            }
        }

        objetivo.setActivo(false);
        usuarioRepo.save(objetivo);
        return Map.of("mensaje", "Integrante eliminado correctamente del equipo activo.");
    }
}
