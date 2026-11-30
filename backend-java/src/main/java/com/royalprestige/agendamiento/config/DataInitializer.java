package com.royalprestige.agendamiento.config;

import com.royalprestige.agendamiento.model.entity.*;
import com.royalprestige.agendamiento.model.enums.*;
import com.royalprestige.agendamiento.repository.*;
import com.royalprestige.agendamiento.service.HorarioService;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

@Component
public class DataInitializer implements CommandLineRunner {

    private final DistribucionRepository distribucionRepo;
    private final BarrioRepository barrioRepo;
    private final UsuarioRepository usuarioRepo;
    private final OrdenCitaRepository citaRepo;
    private final HorarioService horarioService;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(
            DistribucionRepository distribucionRepo,
            BarrioRepository barrioRepo,
            UsuarioRepository usuarioRepo,
            OrdenCitaRepository citaRepo,
            HorarioService horarioService,
            PasswordEncoder passwordEncoder) {
        this.distribucionRepo = distribucionRepo;
        this.barrioRepo = barrioRepo;
        this.usuarioRepo = usuarioRepo;
        this.citaRepo = citaRepo;
        this.horarioService = horarioService;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (usuarioRepo.count() > 0) return;

        Distribucion dist = new Distribucion();
        dist.setNombreDistribucion("Royal Prestige Bogotá Elite");
        dist.setDireccionOficina("Calle 100 # 15-20, Bogotá");
        dist.setTelefonoContacto("3001234567");
        dist.setCorreoContacto("contacto@royalprestige.com");
        dist = distribucionRepo.save(dist);

        Barrio chapinero = crearBarrio("Chapinero", "Bogotá", "Chapinero", "4.64862000", "-74.06283000");
        Barrio cedritos = crearBarrio("Cedritos", "Bogotá", "Usaquén", "4.72444000", "-74.03583000");
        Barrio salitre = crearBarrio("Salitre", "Bogotá", "Teusaquillo", "4.65805000", "-74.10416000");
        Barrio usaquen = crearBarrio("Santa Bárbara", "Bogotá", "Usaquén", "4.70222000", "-74.04194000");
        Barrio suba = crearBarrio("Colina Campestre", "Bogotá", "Suba", "4.73277000", "-74.06527000");

        Usuario admin = new Usuario();
        admin.setDistribucion(dist);
        admin.setNombreCompleto("Administrador Principal");
        admin.setUsername("administrador");
        admin.setCorreo("administrador@royalprestige.com");
        admin.setCelular("3000000001");
        admin.setPasswordHash(passwordEncoder.encode("1234"));
        admin.setRol(RolUsuario.DISTRIBUIDOR);
        admin.setRango(RangoUsuario.ELITE_NETWORK_LEADER);
        admin.setEsPrincipal(true);
        admin.setCodigoUsuario("DIST-001");
        admin.setBarrioBase(chapinero);
        admin.setDireccionBase("Calle 100 # 15-20, Bogotá");
        admin.setLatitudBase(chapinero.getLatitud());
        admin.setLongitudBase(chapinero.getLongitud());
        admin = usuarioRepo.save(admin);

        Usuario carlos = crearExperto(dist, admin, chapinero, "Carrera 13 # 63-20", "Carlos Mendoza", "carlos", "carlos@royalprestige.com", "3001112233", "EXP-205");
        Usuario manuel = crearExperto(dist, admin, cedritos, "Calle 140 # 12-30", "Manuel Torres", "manuel", "manuel@royalprestige.com", "3004445566", "EXP-206");
        crearExperto(dist, admin, salitre, "Avenida Esperanza # 50-10", "Laura Gómez", "laura", "laura@royalprestige.com", "3007778899", "EXP-207");

        crearCitaDemo(admin, carlos, usaquen, "Familia Rojas", "Carrera 15 # 118-40", LocalDate.now(), LocalTime.of(10, 0), TipoDemostracion.PERSONAL, EstadoCita.ACEPTADA);
        crearCitaDemo(admin, manuel, suba, "Familia Castro", "Calle 138 # 58-20", LocalDate.now().plusDays(1), LocalTime.of(15, 0), TipoDemostracion.COMPARTIDA, EstadoCita.ASIGNADA);
    }

    private Barrio crearBarrio(String nombre, String ciudad, String zona, String lat, String lon) {
        Barrio b = new Barrio();
        b.setNombreBarrio(nombre);
        b.setCiudad(ciudad);
        b.setLocalidadOZona(zona);
        b.setLatitud(new BigDecimal(lat));
        b.setLongitud(new BigDecimal(lon));
        return barrioRepo.save(b);
    }

    private Usuario crearExperto(Distribucion dist, Usuario jefe, Barrio barrio, String dirBase, String nombre, String user, String correo, String cel, String cod) {
        Usuario u = new Usuario();
        u.setDistribucion(dist);
        u.setJefe(jefe);
        u.setBarrioBase(barrio);
        u.setDireccionBase(dirBase);
        u.setLatitudBase(barrio.getLatitud());
        u.setLongitudBase(barrio.getLongitud());
        u.setNombreCompleto(nombre);
        u.setUsername(user);
        u.setCorreo(correo);
        u.setCelular(cel);
        u.setPasswordHash(passwordEncoder.encode("1234"));
        u.setRol(RolUsuario.EXPERTO);
        u.setRango(RangoUsuario.EXPERTO);
        u.setEsPrincipal(false);
        u.setCodigoUsuario(cod);
        u = usuarioRepo.save(u);
        horarioService.obtenerOCrearHorario(u);
        return u;
    }

    private void crearCitaDemo(Usuario dist, Usuario experto, Barrio barrio, String nomCliente, String dir, LocalDate fecha, LocalTime hora, TipoDemostracion tipo, EstadoCita estado) {
        DatosCliente dc = new DatosCliente();
        dc.setNombreCliente(nomCliente);
        dc.setDireccion(dir);
        dc.setCelular("3109998877");
        dc.setBarrio(barrio);
        dc.setLatitud(barrio.getLatitud());
        dc.setLongitud(barrio.getLongitud());

        OrdenCita cita = new OrdenCita();
        cita.setFechaCita(fecha);
        cita.setHoraCita(hora);
        cita.setDuracionEstimadaHoras(4);
        cita.setTipoDemostracion(tipo);
        cita.setEstadoCita(estado);
        cita.setDatosCliente(dc);
        cita.setExpertoAsignado(experto);
        cita.setDistribuidorCreador(dist);
        cita.setObservacionesPerfilCliente("Interesados en batería de 7 piezas");
        cita = citaRepo.save(cita);
        horarioService.reservarBloque(experto, cita, fecha, hora, 4);
    }
}
