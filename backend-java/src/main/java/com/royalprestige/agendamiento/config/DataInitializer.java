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
        Distribucion dist = distribucionRepo.findAll().stream().findFirst().orElseGet(() -> {
            Distribucion d = new Distribucion();
            d.setNombreDistribucion("Royal Prestige Bogotá Elite");
            d.setDireccionOficina("Calle 100 # 15-20, Bogotá");
            d.setTelefonoContacto("3001234567");
            d.setCorreoContacto("contacto@royalprestige.com");
            return distribucionRepo.save(d);
        });

        Barrio chapinero = obtenerOCrearBarrio("Chapinero", "Bogotá", "Chapinero", "4.64862000", "-74.06283000");
        Barrio cedritos = obtenerOCrearBarrio("Cedritos", "Bogotá", "Usaquén", "4.72444000", "-74.03583000");
        Barrio salitre = obtenerOCrearBarrio("Salitre", "Bogotá", "Teusaquillo", "4.65805000", "-74.10416000");
        Barrio usaquen = obtenerOCrearBarrio("Santa Bárbara", "Bogotá", "Usaquén", "4.70222000", "-74.04194000");
        Barrio suba = obtenerOCrearBarrio("Colina Campestre", "Bogotá", "Suba", "4.73277000", "-74.06527000");

        Distribucion finalDist = dist;
        Usuario admin = usuarioRepo.findByUsernameIgnoreCase("administrador").orElseGet(() -> {
            Usuario a = new Usuario();
            a.setDistribucion(finalDist);
            a.setNombreCompleto("Administrador Principal");
            a.setUsername("administrador");
            a.setCorreo("administrador@royalprestige.com");
            a.setCelular("3000000001");
            a.setPasswordHash(passwordEncoder.encode("1234"));
            a.setRol(RolUsuario.DISTRIBUIDOR);
            a.setRango(RangoUsuario.ELITE_NETWORK_LEADER);
            a.setEsPrincipal(true);
            a.setCodigoUsuario("DIST-001");
            a.setBarrioBase(chapinero);
            a.setDireccionBase("Calle 100 # 15-20, Bogotá");
            a.setLatitudBase(chapinero.getLatitud());
            a.setLongitudBase(chapinero.getLongitud());
            return usuarioRepo.save(a);
        });

        Usuario andres = crearExpertoSiNoExiste(dist, admin, chapinero, "Carrera 13 # 63-20, Bogotá", "Andrés Gallo", "andres.gallo", "andres.gallo@royalprestige.com", "3001112233", "EXP-301");
        Usuario johan = crearExpertoSiNoExiste(dist, admin, cedritos, "Calle 140 # 12-30, Bogotá", "Johan Galeano", "johan.galeano", "johan.galeano@royalprestige.com", "3004445566", "EXP-302");
        crearExpertoSiNoExiste(dist, admin, salitre, "Avenida Esperanza # 50-10, Bogotá", "Diego Rico", "diego.rico", "diego.rico@royalprestige.com", "3007778899", "EXP-303");

        if (citaRepo.count() == 0) {
            crearCitaDemo(admin, andres, usaquen, "Familia Rojas", "Carrera 15 # 118-40", LocalDate.now(), LocalTime.of(10, 0), TipoDemostracion.PERSONAL, EstadoCita.ACEPTADA);
            crearCitaDemo(admin, johan, suba, "Familia Castro", "Calle 138 # 58-20", LocalDate.now().plusDays(1), LocalTime.of(15, 0), TipoDemostracion.COMPARTIDA, EstadoCita.ASIGNADA);
        }
    }

    private Barrio obtenerOCrearBarrio(String nombre, String ciudad, String zona, String lat, String lon) {
        return barrioRepo.findFirstByNombreBarrioIgnoreCaseAndCiudadIgnoreCase(nombre, ciudad).orElseGet(() -> {
            Barrio b = new Barrio();
            b.setNombreBarrio(nombre);
            b.setCiudad(ciudad);
            b.setLocalidadOZona(zona);
            b.setLatitud(new BigDecimal(lat));
            b.setLongitud(new BigDecimal(lon));
            return barrioRepo.save(b);
        });
    }

    private Usuario crearExpertoSiNoExiste(Distribucion dist, Usuario jefe, Barrio barrio, String dirBase, String nombre, String user, String correo, String cel, String cod) {
        return usuarioRepo.findByUsernameIgnoreCase(user).orElseGet(() -> {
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
        });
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
