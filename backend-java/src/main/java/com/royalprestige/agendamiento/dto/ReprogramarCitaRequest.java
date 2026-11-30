package com.royalprestige.agendamiento.dto;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;
import java.time.LocalTime;

public record ReprogramarCitaRequest(
    @NotNull LocalDate nuevaFecha,
    @NotNull LocalTime nuevaHoraInicio
) {}
