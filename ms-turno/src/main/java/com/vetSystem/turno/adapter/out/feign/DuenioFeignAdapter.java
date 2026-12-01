package com.vetSystem.turno.adapter.out.feign;

import com.vetSystem.turno.domain.exception.ServicioNoDisponibleException;
import com.vetSystem.turno.domain.port.out.DuenioServicePort;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class DuenioFeignAdapter implements DuenioServicePort {

    private final DuenioFeignClient client;

    // Igual que mascota y veterinario: el 404 de ms-duenio no es un fallo del circuito (devuelve null);
    // cualquier otro error de Feign se reintenta y lo registra el Circuit Breaker
    @Override
    @CircuitBreaker(name = "duenioService", fallbackMethod = "fallbackDuenio")
    @Retry(name = "duenioService", fallbackMethod = "fallbackDuenio")
    public String obtenerNombreCompleto(Long duenioId) {
        try {
            DuenioResponse duenio = client.findById(duenioId);
            return duenio.getNombre() + " " + duenio.getApellido();
        } catch (FeignException.NotFound e) {
            return null;
        }
    }

    // Lo llaman el Retry (reintentos agotados) y el Circuit Breaker (circuito abierto o fallo);
    // si el Retry ya armo la excepcion, se propaga sin volver a envolver el mensaje
    private String fallbackDuenio(Long duenioId, Throwable ex) {
        if (ex instanceof ServicioNoDisponibleException servicioNoDisponible) {
            throw servicioNoDisponible;
        }
        throw new ServicioNoDisponibleException(
                "El servicio de duenios no esta disponible: " + ex.getMessage());
    }
}
