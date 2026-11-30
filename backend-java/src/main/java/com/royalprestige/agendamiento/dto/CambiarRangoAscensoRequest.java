package com.royalprestige.agendamiento.dto;

import com.royalprestige.agendamiento.model.enums.RangoUsuario;
import com.royalprestige.agendamiento.model.enums.RolUsuario;
import jakarta.validation.constraints.NotNull;

public record CambiarRangoAscensoRequest(
    @NotNull RolUsuario nuevoRol,
    @NotNull RangoUsuario nuevoRango
) {}
