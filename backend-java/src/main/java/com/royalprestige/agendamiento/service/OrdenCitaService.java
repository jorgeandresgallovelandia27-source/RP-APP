package com.royalprestige.agendamiento.service;

import com.royalprestige.agendamiento.dto.*;
import com.royalprestige.agendamiento.model.entity.*;
import com.royalprestige.agendamiento.model.enums.EstadoCita;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import com.royalprestige.agendamiento.repository.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.time.LocalDate;
import java.util.List;

@Service
public class OrdenCitaService {

    private final OrdenCitaRepository citaRepo;
    private final BarrioRepository barrioRepo;
    private final UsuarioRepository usuarioRepo;
    private final RegistroRechazoRepository rechazoRepo;
    private final HorarioService horarioService;
    private final GestorAsignacionService gestorAsignacion;

    public OrdenCitaService(
            OrdenCitaRepository citaRepo,
            BarrioRepository barrioRepo,
            UsuarioRepository usuarioRepo,
            RegistroRechazoRepository rechazoRepo,
            HorarioService horarioService,
            GestorAsignacionService gestorAsignacion) {
        this.citaRepo = citaRepo;
        this.barrioRepo = barrioRepo;
        this.usuarioRepo = usuarioRepo;
        this.rechazoRepo = rechazoRepo;
        this.horarioService = horarioService;
        this.gestorAsignacion = gestorAsignacion;
    }

    @Transactional
    public OrdenCita agendarCita(Integer idUsuarioActual, CrearCitaRequest req) {
        Usuario usuario = usuarioRepo.findById(idUsuarioActual)
            .orElseThrow(() -> new IllegalArgumentException("Usuario no encontrado"));
        Barrio barrio = barrioRepo.findById(req.idBarrioCliente())
            .orElseThrow(() -> new IllegalArgumentException("Barrio no encontrado"));

        DatosCliente cliente = new DatosCliente();
        cliente.setNombreCliente(req.nombreCliente());
        cliente.setDireccion(req.direccionCliente());
        cliente.setCelular(req.celularCliente());
        cliente.setTelefonoFijo(req.telefonoFijoCliente());
        cliente.setBarrio(barrio);
        cliente.setLatitud(req.latitudCliente() != null ? req.latitudCliente() : barrio.getLatitud());
        cliente.setLongitud(req.longitudCliente() != null ? req.longitudCliente() : barrio.getLongitud());

        OrdenCita cita = new OrdenCita();
        cita.setFechaCita(req.fechaCita());
        cita.setHoraCita(req.horaCita());
        int duracion = req.duracionHoras() != null ? Math.max(req.duracionHoras(), 4) : 4;
        cita.setDuracionEstimadaHoras(duracion);
        cita.setTipoDemostracion(req.tipoDemostracion());
        cita.setObservacionesPerfilCliente(req.observacionesPerfilCliente());
        cita.setNombreEmprendedorNovato(req.nombreEmprendedorNovato());
        cita.setCelularEmprendedorNovato(req.celularEmprendedorNovato());
        cita.setCodigoEmprendedorNovato(req.codigoEmprendedorNovato());
        cita.setEsCompartida(Boolean.TRUE.equals(req.esCompartida()));
        cita.setEsAcompanamiento(Boolean.TRUE.equals(req.esAcompanamiento()));
        cita.setEstadoIngredientes(req.estadoIngredientes());
        cita.setTipoComida(req.tipoComida());
        cita.setNumeroPersonas(req.numeroPersonas());
        cita.setCitaPor(req.citaPor());
        cita.setReferido(req.referido());
        cita.setDatosCliente(cliente);

        Usuario expertoObjetivo;
        if (usuario.getRol() == RolUsuario.EXPERTO) {
            expertoObjetivo = usuario;
            cita.setEstadoCita(EstadoCita.ACEPTADA);
        } else {
            cita.setDistribuidorCreador(usuario);
            var candidato = gestorAsignacion.asignarExpertoOptimo(cita, usuario);
            expertoObjetivo = candidato.experto();
            cita.setDistanciaAsignacionMetros(candidato.distanciaMetros());
            cita.setTiempoTrasladoSeg(candidato.duracionSegundos());
            cita.setEstadoCita(EstadoCita.ASIGNADA);
        }

        cita.setExpertoAsignado(expertoObjetivo);
        OrdenCita guardada = citaRepo.save(cita);
        horarioService.reservarBloque(expertoObjetivo, guardada, guardada.getFechaCita(), guardada.getHoraCita(), duracion);
        return guardada;
    }

    @Transactional
    public OrdenCita aceptarCita(Integer numeroOrden, Integer idExperto) {
        OrdenCita cita = citaRepo.findById(numeroOrden)
            .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        if (cita.getExpertoAsignado() == null || !cita.getExpertoAsignado().getIdUsuario().equals(idExperto)) {
            throw new SecurityException("Solo el experto asignado puede aceptar esta cita.");
        }
        cita.setEstadoCita(EstadoCita.ACEPTADA);
        return citaRepo.save(cita);
    }

    @Transactional
    public OrdenCita reprogramar(Integer numeroOrden, ReprogramarCitaRequest req) {
        OrdenCita cita = citaRepo.findById(numeroOrden)
            .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        if (cita.getEstadoCita() == EstadoCita.REALIZADA || cita.getEstadoCita() == EstadoCita.CANCELADA) {
            throw new IllegalStateException("No se puede reprogramar una cita realizada o cancelada.");
        }
        horarioService.liberarBloquePorOrden(numeroOrden);
        cita.setFechaCita(req.nuevaFecha());
        cita.setHoraCita(req.nuevaHoraInicio());
        cita.setEstadoCita(EstadoCita.ASIGNADA);
        horarioService.reservarBloque(cita.getExpertoAsignado(), cita, req.nuevaFecha(), req.nuevaHoraInicio(), cita.getDuracionEstimadaHoras());
        return citaRepo.save(cita);
    }

    @Transactional
    public OrdenCita cancelar(Integer numeroOrden) {
        OrdenCita cita = citaRepo.findById(numeroOrden)
            .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        horarioService.liberarBloquePorOrden(numeroOrden);
        cita.setEstadoCita(EstadoCita.CANCELADA);
        return citaRepo.save(cita);
    }

    @Transactional
    public OrdenCita registrarCierre(Integer numeroOrden, CierreCitaRequest req) {
        OrdenCita cita = citaRepo.findById(numeroOrden)
            .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        cita.setCodigoResultado(req.codigoResultado());
        cita.setAbrepuertas(req.abrepuertas());
        cita.setFirmaCliente(req.firmaCliente());
        cita.setFirmaImagenBase64(req.firmaImagenBase64());
        cita.setAuxilio(req.auxilio());
        if (req.referido() != null && !req.referido().isBlank()) {
            cita.setReferido(req.referido());
        }
        cita.setFechaCierre(LocalDate.now());
        cita.setEstadoCita(EstadoCita.REALIZADA);
        return citaRepo.save(cita);
    }

    @Transactional
    public OrdenCita rechazarYReasignar(Integer numeroOrden, Integer idExperto, RechazoCitaRequest req) {
        OrdenCita cita = citaRepo.findById(numeroOrden)
            .orElseThrow(() -> new IllegalArgumentException("Cita no encontrada"));
        Usuario experto = usuarioRepo.findById(idExperto)
            .orElseThrow(() -> new IllegalArgumentException("Experto no encontrado"));

        RegistroRechazo rechazo = new RegistroRechazo();
        rechazo.setOrdenCita(cita);
        rechazo.setExperto(experto);
        rechazo.setMotivo(req.motivo());
        rechazo.setDetalleOtroMotivo(req.detalleOtroMotivo());
        rechazoRepo.save(rechazo);

        horarioService.liberarBloquePorOrden(numeroOrden);
        cita.setEstadoCita(EstadoCita.RECHAZADA_EN_REASIGNACION);
        cita.setExpertoAsignado(null);

        try {
            Usuario creador = cita.getDistribuidorCreador() != null ? cita.getDistribuidorCreador() : experto.getJefe();
            var siguiente = gestorAsignacion.asignarExpertoOptimo(cita, creador);
            cita.setExpertoAsignado(siguiente.experto());
            cita.setDistanciaAsignacionMetros(siguiente.distanciaMetros());
            cita.setTiempoTrasladoSeg(siguiente.duracionSegundos());
            cita.setEstadoCita(EstadoCita.ASIGNADA);
            horarioService.reservarBloque(siguiente.experto(), cita, cita.getFechaCita(), cita.getHoraCita(), cita.getDuracionEstimadaHoras());
        } catch (IllegalStateException ignored) {
            // Queda en RECHAZADA_EN_REASIGNACION si no hay más expertos disponibles
        }
        return citaRepo.save(cita);
    }

    public List<OrdenCita> agendaExperto(Integer idExperto, LocalDate inicio, LocalDate fin) {
        return citaRepo.findByExpertoAsignadoIdUsuarioAndFechaCitaBetweenOrderByFechaCitaAscHoraCitaAsc(idExperto, inicio, fin);
    }

    public List<OrdenCita> pendientesReasignacion() {
        return citaRepo.findByEstadoCitaOrderByFechaCitaAscHoraCitaAsc(EstadoCita.RECHAZADA_EN_REASIGNACION);
    }
}
