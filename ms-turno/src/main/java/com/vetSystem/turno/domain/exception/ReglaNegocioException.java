package com.vetSystem.turno.domain.exception;

// Regla de negocio que impide registrar el turno (por ejemplo, el maximo de turnos por dia)
public class ReglaNegocioException extends RuntimeException {
    public ReglaNegocioException(String message) {
        super(message);
    }
}
