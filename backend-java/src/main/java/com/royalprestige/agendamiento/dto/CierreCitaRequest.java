package com.royalprestige.agendamiento.dto;

import com.royalprestige.agendamiento.model.enums.CodigoResultado;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;

public record CierreCitaRequest(
    @NotNull CodigoResultado codigoResultado,
    @NotNull Boolean abrepuertas,
    @NotNull Boolean firmaCliente,
    String firmaImagenBase64,
    BigDecimal auxilio,
    String referido
) {}
