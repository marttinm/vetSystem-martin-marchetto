package com.vetSystem.turno.adapter.out.feign;

import com.vetSystem.turno.domain.exception.ServicioNoDisponibleException;
import com.vetSystem.turno.domain.port.out.MascotaServicePort;
import feign.FeignException;
import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import io.github.resilience4j.retry.annotation.Retry;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@Component
@RequiredArgsConstructor
public class MascotaFeignAdapter implements MascotaServicePort {

    private final MascotaFeignClient client;

    // El 404 de ms-mascota se traduce a false y no cuenta como fallo del circuito;
    // cualquier otro error de Feign se reintenta y lo registra el Circuit Breaker
    @Override
    @CircuitBreaker(name = "mascotaService", fallbackMethod = "fallbackMascota")
    @Retry(name = "mascotaService", fallbackMethod = "fallbackMascota")
    public boolean existsById(Long id) {
        try {
            client.findById(id);
            return true;
        } catch (FeignException.NotFound e) {
            return false;
        }
    }

    // Mismo circuito que existsById: si ms-mascota esta caido, tampoco se puede saber el duenio
    @Override
    @CircuitBreaker(name = "mascotaService", fallbackMethod = "fallbackDuenioId")
    @Retry(name = "mascotaService", fallbackMethod = "fallbackDuenioId")
    public Long findDuenioId(Long mascotaId) {
        try {
            return client.findById(mascotaId).getDuenioId();
        } catch (FeignException.NotFound e) {
            return null;
        }
    }

    // Lo llaman el Retry (reintentos agotados) y el Circuit Breaker (circuito abierto o fallo).
    // Cada metodo necesita su fallback con el mismo tipo de retorno
    private boolean fallbackMascota(Long mascotaId, Throwable ex) {
        throw servicioNoDisponible(ex);
    }

    private Long fallbackDuenioId(Long mascotaId, Throwable ex) {
        throw servicioNoDisponible(ex);
    }

    // Si el Retry ya armo la excepcion, se propaga sin volver a envolver el mensaje
    private ServicioNoDisponibleException servicioNoDisponible(Throwable ex) {
        if (ex instanceof ServicioNoDisponibleException servicioNoDisponible) {
            return servicioNoDisponible;
        }
        return new ServicioNoDisponibleException(
                "El servicio de mascotas no esta disponible: " + ex.getMessage());
    }
}
