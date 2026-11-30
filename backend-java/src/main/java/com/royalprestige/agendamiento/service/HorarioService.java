package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.exception.CruceHorarioException;
import com.royalprestige.agendamiento.model.entity.BloqueHorario;
import com.royalprestige.agendamiento.model.entity.Horario;
import com.royalprestige.agendamiento.model.entity.OrdenCita;
import com.royalprestige.agendamiento.model.entity.Usuario;
import com.royalprestige.agendamiento.repository.BloqueHorarioRepository;
import com.royalprestige.agendamiento.repository.HorarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

@Service
public class HorarioService {

    public static final int BLOQUE_MINIMO_HORAS = 4;

    @Value("${app.agendamiento.hora-apertura:07:00}")
    private String horaAperturaStr;

    @Value("${app.agendamiento.hora-cierre:21:00}")
    private String horaCierreStr;

    private final HorarioRepository horarioRepo;
    private final BloqueHorarioRepository bloqueRepo;

    public HorarioService(HorarioRepository horarioRepo, BloqueHorarioRepository bloqueRepo) {
        this.horarioRepo = horarioRepo;
        this.bloqueRepo = bloqueRepo;
    }

    public Horario obtenerOCrearHorario(Usuario experto) {
        return horarioRepo.findByExpertoIdUsuario(experto.getIdUsuario())
            .orElseGet(() -> {
                Horario h = new Horario();
                h.setExperto(experto);
                return horarioRepo.save(h);
            });
    }

    public boolean verificarDisponibilidad(Integer idHorario, LocalDate fecha, LocalTime horaInicio, int duracionHoras) {
        int duracion = Math.max(duracionHoras, BLOQUE_MINIMO_HORAS);
        LocalTime horaFin = horaInicio.plusHours(duracion);
        return bloqueRepo.findCruces(idHorario, fecha, horaInicio, horaFin).isEmpty();
    }

    public LocalTime sugerirBloqueLibre(Integer idHorario, LocalDate fecha, LocalTime horaDeseada, int duracionHoras) {
        int duracion = Math.max(duracionHoras, BLOQUE_MINIMO_HORAS);
        LocalTime apertura = LocalTime.parse(horaAperturaStr);
        LocalTime cierre = LocalTime.parse(horaCierreStr);
        LocalTime candidato = horaDeseada.isBefore(apertura) ? apertura : horaDeseada;

        while (!candidato.plusHours(duracion).isAfter(cierre)) {
            if (verificarDisponibilidad(idHorario, fecha, candidato, duracion)) {
                return candidato;
            }
            candidato = candidato.plusMinutes(30);
        }
        return null;
    }

    @Transactional
    public BloqueHorario reservarBloque(Usuario experto, OrdenCita cita, LocalDate fecha, LocalTime horaInicio, int duracionHoras) {
        int duracion = Math.max(duracionHoras, BLOQUE_MINIMO_HORAS);
        Horario horario = obtenerOCrearHorario(experto);

        if (!verificarDisponibilidad(horario.getIdHorario(), fecha, horaInicio, duracion)) {
            LocalTime sugerencia = sugerirBloqueLibre(horario.getIdHorario(), fecha, horaInicio, duracion);
            String msg = sugerencia != null
                ? "Cruce de horarios detectado. Siguiente bloque libre sugerido: " + sugerencia
                : "Cruce de horarios detectado y no hay bloques libres de 4h en esa fecha.";
            throw new CruceHorarioException(msg, sugerencia);
        }

        BloqueHorario bloque = new BloqueHorario();
        bloque.setHorario(horario);
        bloque.setOrdenCita(cita);
        bloque.setFecha(fecha);
        bloque.setHoraInicio(horaInicio);
        bloque.setDuracionHoras(duracion);
        bloque.setHoraFinEstimada(horaInicio.plusHours(duracion));
        return bloqueRepo.save(bloque);
    }

    @Transactional
    public void liberarBloquePorOrden(Integer numeroOrden) {
        bloqueRepo.findByOrdenCitaNumeroOrden(numeroOrden).ifPresent(bloqueRepo::delete);
    }

    public BloqueHorario obtenerCitaPreviaDelDia(Integer idHorario, LocalDate fecha, LocalTime horaCita) {
        List<BloqueHorario> bloques = bloqueRepo.findByHorarioIdHorarioAndFechaOrderByHoraInicioAsc(idHorario, fecha);
        BloqueHorario previa = null;
        for (BloqueHorario b : bloques) {
            if (!b.getHoraFinEstimada().isAfter(horaCita)) {
                previa = b;
            }
        }
        return previa;
    }
}
