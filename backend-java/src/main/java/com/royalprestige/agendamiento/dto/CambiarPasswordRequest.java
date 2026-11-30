package com.royalprestige.agendamiento.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CambiarPasswordRequest(
    @NotBlank @Size(min = 4, message = "La contraseña debe tener al menos 4 caracteres") String nuevaPassword
) {}
