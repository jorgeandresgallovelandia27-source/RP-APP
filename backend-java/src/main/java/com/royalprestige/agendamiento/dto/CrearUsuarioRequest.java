package com.royalprestige.agendamiento.dto;

import com.royalprestige.agendamiento.model.enums.RangoUsuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record CrearUsuarioRequest(
    @NotBlank String nombreCompleto,
    @NotBlank String username,
    @NotBlank String correo,
    @NotBlank String celular,
    @NotBlank String password,
    @NotNull RolUsuario rol,
    RangoUsuario rango,
    @NotNull Integer idBarrioBase
) {}
