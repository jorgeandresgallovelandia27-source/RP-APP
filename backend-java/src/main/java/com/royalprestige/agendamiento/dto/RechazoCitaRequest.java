package com.royalprestige.agendamiento.dto;

import com.royalprestige.agendamiento.model.enums.MotivoRechazo;
import jakarta.validation.constraints.NotNull;

public record RechazoCitaRequest(
    @NotNull MotivoRechazo motivo,
    String detalleOtroMotivo
) {}
