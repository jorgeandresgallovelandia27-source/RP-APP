package com.royalprestige.agendamiento.repository;

import com.royalprestige.agendamiento.model.entity.Usuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface UsuarioRepository extends JpaRepository<Usuario, Integer> {
    Optional<Usuario> findByUsernameIgnoreCase(String username);
    Optional<Usuario> findByCorreoIgnoreCase(String correo);
    List<Usuario> findByJefeIdUsuarioAndActivoTrueOrderByNombreCompletoAsc(Integer idJefe);
    List<Usuario> findByDistribucionIdDistribucionAndActivoTrueOrderByRolAscNombreCompletoAsc(Integer idDistribucion);
    List<Usuario> findByDistribucionIdDistribucionAndRolAndActivoTrue(Integer idDistribucion, RolUsuario rol);
    List<Usuario> findByJefeIdUsuarioAndActivoTrue(Integer idJefe);
}
