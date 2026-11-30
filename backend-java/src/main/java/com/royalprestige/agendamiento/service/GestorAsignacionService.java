package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.model.entity.*;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import com.royalprestige.agendamiento.repository.RegistroRechazoRepository;
import com.royalprestige.agendamiento.repository.UsuarioRepository;
import org.springframework.stereotype.Service;
import java.util.Comparator;
import java.util.List;

@Service
public class GestorAsignacionService {

    public record CandidatoProximidad(
        Usuario experto,
        Barrio barrioOrigen,
        int distanciaMetros,
        int duracionSegundos
    ) {}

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
        List<Usuario> expertos = (distribuidorCreador != null && !Boolean.TRUE.equals(distribuidorCreador.getEsPrincipal()))
            ? usuarioRepo.findByJefeIdUsuarioAndActivoTrue(distribuidorCreador.getIdUsuario())
            : usuarioRepo.findByDistribucionIdDistribucionAndRolAndActivoTrue(
                cita.getDatosCliente().getBarrio() != null && distribuidorCreador != null
                    ? distribuidorCreador.getDistribucion().getIdDistribucion()
                    : 1,
                RolUsuario.EXPERTO
            );

        // Si un distribuidor secundario no tiene suficientes propios disponibles, respalda con expertos activos de la distribución
        if (expertos.isEmpty() && distribuidorCreador != null) {
            expertos = usuarioRepo.findByDistribucionIdDistribucionAndRolAndActivoTrue(
                distribuidorCreador.getDistribucion().getIdDistribucion(), RolUsuario.EXPERTO
            );
        }

        Barrio destino = cita.getDatosCliente().getBarrio();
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
                Barrio origen = (previa != null && previa.getOrdenCita() != null)
                    ? previa.getOrdenCita().getDatosCliente().getBarrio()
                    : exp.getBarrioBase();
                OpenStreetMapService.ResultadoRuta ruta = osmService.calcularRuta(origen, destino);
                return new CandidatoProximidad(exp, origen, ruta.distanciaMetros(), ruta.duracionSegundos());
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
