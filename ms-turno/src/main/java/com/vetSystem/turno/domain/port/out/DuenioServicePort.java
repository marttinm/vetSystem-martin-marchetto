package com.vetSystem.turno.domain.port.out;

// Puerto de salida hacia ms-duenio: el dominio solo pide el nombre del duenio, sin saber nada de HTTP
public interface DuenioServicePort {

    // Devuelve "nombre apellido", o null si el duenio no existe
    String obtenerNombreCompleto(Long duenioId);
}
