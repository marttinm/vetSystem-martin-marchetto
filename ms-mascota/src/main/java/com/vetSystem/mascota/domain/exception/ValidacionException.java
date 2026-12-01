package com.vetSystem.mascota.domain.exception;

// Regla de negocio no cumplida por los datos de la mascota (por ejemplo, la edad minima)
public class ValidacionException extends RuntimeException {
    public ValidacionException(String mensaje) {
        super(mensaje);
    }
}
