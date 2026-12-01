package com.vetSystem.turno.domain.port.out;

// Puerto de salida hacia ms-mascota: el dominio solo pregunta si existe, sin saber nada de HTTP
public interface MascotaServicePort {

    boolean existsById(Long id);

    // El turno no guarda el duenio: se obtiene de la mascota. Devuelve null si la mascota no existe
    Long findDuenioId(Long mascotaId);
}
