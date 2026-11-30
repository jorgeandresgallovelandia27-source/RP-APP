package com.royalprestige.agendamiento.exception;

import java.time.LocalTime;

public class CruceHorarioException extends RuntimeException {
    private final LocalTime horaSugerida;

    public CruceHorarioException(String message, LocalTime horaSugerida) {
        super(message);
        this.horaSugerida = horaSugerida;
    }

    public LocalTime getHoraSugerida() {
        return horaSugerida;
    }
}
