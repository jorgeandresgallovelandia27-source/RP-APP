package com.royalprestige.agendamiento.dto;

public record LoginResponse(
    String token,
    Integer idUsuario,
    String nombreCompleto,
    String username,
    String rol,
    String rango,
    boolean esPrincipal,
    Integer idDistribucion,
    String nombreDistribucion
) {}
