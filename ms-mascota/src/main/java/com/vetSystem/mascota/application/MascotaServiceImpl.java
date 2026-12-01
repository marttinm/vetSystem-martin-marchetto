package com.vetSystem.mascota.application;

import com.vetSystem.mascota.domain.exception.MascotaNotFoundException;
import com.vetSystem.mascota.domain.exception.ValidacionException;
import com.vetSystem.mascota.domain.model.Mascota;
import com.vetSystem.mascota.domain.port.in.MascotaService;
import com.vetSystem.mascota.domain.port.out.MascotaRepositoryPort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
public class MascotaServiceImpl implements MascotaService {

    private static final int DIAS_MINIMOS_DE_VIDA = 30;

    private final MascotaRepositoryPort mascotaRepository;

    public MascotaServiceImpl(MascotaRepositoryPort mascotaRepository) {
        this.mascotaRepository = mascotaRepository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mascota> findAll() {
        return mascotaRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Mascota findById(Long id) {
        return mascotaRepository.findById(id)
                .orElseThrow(() -> new MascotaNotFoundException(id));
    }

    @Override
    @Transactional(readOnly = true)
    public List<Mascota> findByDuenioId(Long duenioId) {
        return mascotaRepository.findByDuenioId(duenioId);
    }

    @Override
    @Transactional
    public Mascota save(Mascota mascota) {
        validarEdadMinima(mascota.getFechaNacimiento());
        mascota.setId(null);
        return mascotaRepository.save(mascota);
    }

    @Override
    @Transactional
    public Mascota update(Long id, Mascota mascota) {
        Mascota existente = findById(id);
        existente.setNombre(mascota.getNombre());
        existente.setEspecie(mascota.getEspecie());
        existente.setRaza(mascota.getRaza());
        existente.setFechaNacimiento(mascota.getFechaNacimiento());
        existente.setDuenioId(mascota.getDuenioId());
        return mascotaRepository.save(existente);
    }

    @Override
    @Transactional
    public void deleteById(Long id) {
        findById(id);
        mascotaRepository.deleteById(id);
    }

    // Regla de negocio: no se registran mascotas con menos de 30 dias de vida.
    // Vive en el servicio y no en el controller ni con Bean Validation: es logica del dominio
    private void validarEdadMinima(LocalDate fechaNacimiento) {
        if (fechaNacimiento == null) {
            throw new ValidacionException("La fecha de nacimiento es obligatoria");
        }
        long diasDeVida = ChronoUnit.DAYS.between(fechaNacimiento, LocalDate.now());
        if (diasDeVida < DIAS_MINIMOS_DE_VIDA) {
            throw new ValidacionException(
                    "La mascota debe tener al menos 30 días de vida para ser registrada");
        }
    }
}
