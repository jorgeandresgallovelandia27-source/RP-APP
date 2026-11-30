package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.model.entity.*;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import com.royalprestige.agendamiento.repository.RegistroRechazoRepository;
import com.royalprestige.agendamiento.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;

@Service
public class GestorAsignacionService {

    public record CandidatoProximidad(Usuario experto, int distanciaMetros, int duracionSegundos) {}

    private final UsuarioRepository usuarioRepo;
    private final HorarioService horarioService;
    private final OpenStreetMapService osmService;
    private final RegistroRechazoRepository rechazoRepo;

    public GestorAsignacionService(
            UsuarioRepository usuarioRepo,
            HorarioService horarioService,
            OpenStreetMapService osmService,
            RegistroRechazoRepository rechazoRepo) {
        this.usuarioRepo = usuarioRepo;
        this.horarioService = horarioService;
        this.osmService = osmService;
        this.rechazoRepo = rechazoRepo;
    }

    public List<CandidatoProximidad> listarCandidatosOrdenados(OrdenCita cita, Usuario distribuidorCreador) {
        Integer idDist = distribuidorCreador != null ? distribuidorCreador.getDistribucion().getIdDistribucion() : 1;

        List<Usuario> expertos = (distribuidorCreador != null && !Boolean.TRUE.equals(distribuidorCreador.getEsPrincipal()))
            ? usuarioRepo.findByJefeIdUsuarioAndActivoTrue(distribuidorCreador.getIdUsuario())
            : usuarioRepo.findByDistribucionIdDistribucionAndRolAndActivoTrue(idDist, RolUsuario.EXPERTO);

        if (expertos.isEmpty() && distribuidorCreador != null) {
            expertos = usuarioRepo.findByDistribucionIdDistribucionAndRolAndActivoTrue(idDist, RolUsuario.EXPERTO);
        }

        DatosCliente dc = cita.getDatosCliente();
        BigDecimal latDest = dc.getLatitud() != null ? dc.getLatitud() : dc.getBarrio().getLatitud();
        BigDecimal lonDest = dc.getLongitud() != null ? dc.getLongitud() : dc.getBarrio().getLongitud();
        int duracion = Math.max(cita.getDuracionEstimadaHoras(), HorarioService.BLOQUE_MINIMO_HORAS);

        return expertos.stream()
            .filter(exp -> exp.getRol() == RolUsuario.EXPERTO && Boolean.TRUE.equals(exp.getActivo()))
            .filter(exp -> cita.getNumeroOrden() == null
                || !rechazoRepo.existsByOrdenCitaNumeroOrdenAndExpertoIdUsuario(cita.getNumeroOrden(), exp.getIdUsuario()))
            .filter(exp -> {
                Horario h = horarioService.obtenerOCrearHorario(exp);
                return horarioService.verificarDisponibilidad(h.getIdHorario(), cita.getFechaCita(), cita.getHoraCita(), duracion);
            })
            .map(exp -> {
                Horario h = horarioService.obtenerOCrearHorario(exp);
                BloqueHorario previa = horarioService.obtenerCitaPreviaDelDia(h.getIdHorario(), cita.getFechaCita(), cita.getHoraCita());

                BigDecimal latOrig;
                BigDecimal lonOrig;
                if (previa != null && previa.getOrdenCita() != null) {
                    DatosCliente prevCliente = previa.getOrdenCita().getDatosCliente();
                    latOrig = prevCliente.getLatitud() != null ? prevCliente.getLatitud() : prevCliente.getBarrio().getLatitud();
                    lonOrig = prevCliente.getLongitud() != null ? prevCliente.getLongitud() : prevCliente.getBarrio().getLongitud();
                } else {
                    latOrig = exp.getLatitudBase() != null ? exp.getLatitudBase()
                        : (exp.getBarrioBase() != null ? exp.getBarrioBase().getLatitud() : null);
                    lonOrig = exp.getLongitudBase() != null ? exp.getLongitudBase()
                        : (exp.getBarrioBase() != null ? exp.getBarrioBase().getLongitud() : null);
                }

                OpenStreetMapService.ResultadoRuta ruta = osmService.calcularRutaCoordenadas(latOrig, lonOrig, latDest, lonDest);
                return new CandidatoProximidad(exp, ruta.distanciaMetros(), ruta.duracionSegundos());
            })
            .sorted(Comparator.comparingInt(CandidatoProximidad::duracionSegundos))
            .toList();
    }

    public CandidatoProximidad asignarExpertoOptimo(OrdenCita cita, Usuario distribuidorCreador) {
        return listarCandidatosOrdenados(cita, distribuidorCreador).stream()
            .findFirst()
            .orElseThrow(() -> new IllegalStateException(
                "No hay expertos disponibles con bloque libre de 4 horas para esta fecha y hora."
            ));
    }
}
