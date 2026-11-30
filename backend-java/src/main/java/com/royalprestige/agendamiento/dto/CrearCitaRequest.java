package com.royalprestige.agendamiento.dto;

import com.royalprestige.agendamiento.model.enums.EstadoIngredientes;
import com.royalprestige.agendamiento.model.enums.TipoDemostracion;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalTime;

public record CrearCitaRequest(
    @NotNull LocalDate fechaCita,
    @NotNull LocalTime horaCita,
    Integer duracionHoras,
    @NotNull TipoDemostracion tipoDemostracion,
    String observacionesPerfilCliente,
    String nombreEmprendedorNovato,
    String celularEmprendedorNovato,
    String codigoEmprendedorNovato,
    Boolean esCompartida,
    Boolean esAcompanamiento,
    EstadoIngredientes estadoIngredientes,
    String tipoComida,
    Integer numeroPersonas,
    String citaPor,
    String referido,
    @NotBlank String nombreCliente,
    @NotBlank String direccionCliente,
    @NotBlank String celularCliente,
    String telefonoFijoCliente,
    Integer idBarrioCliente,
    String nombreBarrioCliente,
    String ciudadCliente,
    String zonaCliente,
    BigDecimal latitudCliente,
    BigDecimal longitudCliente
) {}
