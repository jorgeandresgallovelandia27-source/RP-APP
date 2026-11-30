package com.royalprestige.agendamiento.dto;

import com.royalprestige.agendamiento.model.enums.RangoUsuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CrearUsuarioRequest(
    @NotBlank String nombreCompleto,
    @NotBlank String username,
    @NotBlank String correo,
    @NotBlank String celular,
    @NotBlank String password,
    @NotNull RolUsuario rol,
    RangoUsuario rango,
    Integer idBarrioBase,
    String direccionBase,
    String nombreBarrio,
    String ciudad,
    String zona,
    BigDecimal latitud,
    BigDecimal longitud
) {}
