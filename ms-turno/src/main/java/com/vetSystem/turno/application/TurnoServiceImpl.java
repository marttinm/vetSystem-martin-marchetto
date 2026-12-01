package com.vetSystem.turno.application;

import com.vetSystem.turno.domain.exception.MascotaNotFoundException;
import com.vetSystem.turno.domain.exception.ReglaNegocioException;
import com.vetSystem.turno.domain.exception.ServicioNoDisponibleException;
import com.vetSystem.turno.domain.exception.TurnoNotFoundException;
import com.vetSystem.turno.domain.exception.TurnoSuperpuestoException;
import com.vetSystem.turno.domain.exception.VeterinarioNotFoundException;
import com.vetSystem.turno.domain.model.EstadoTurno;
import com.vetSystem.turno.domain.model.Turno;
import com.vetSystem.turno.domain.port.in.TurnoService;
import com.vetSystem.turno.domain.port.out.DuenioServicePort;
import com.vetSystem.turno.domain.port.out.MascotaServicePort;
import com.vetSystem.turno.domain.port.out.TurnoRepositoryPort;
import com.vetSystem.turno.domain.port.out.VeterinarioServicePort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class TurnoServiceImpl implements TurnoService {

    private static final int MAXIMO_TURNOS_POR_DIA = 8;
    private static final String DUENIO_NO_DISPONIBLE = "No disponible";

    private final TurnoRepositoryPort turnoRepository;
    private final MascotaServicePort mascotaService;
    private final VeterinarioServicePort veterinarioService;
    private final DuenioServicePort duenioService;

    public TurnoServiceImpl(TurnoRepositoryPort turnoRepository,
                            MascotaServicePort mascotaService,
                            VeterinarioServicePort veterinarioService,
                            DuenioServicePort duenioService) {
        this.turnoRepository = turnoRepository;
        this.mascotaService = mascotaService;
        this.veterinarioService = veterinarioService;
        this.duenioService = duenioService;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Turno> findAll() {
        return turnoRepository.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public Turno findById(Long id) {
        return turnoRepository.findById(id)
                .orElseThrow(() -> new TurnoNotFoundException(id));
    }

    // El turno solo guarda el mascotaId: el duenio sale de ms-mascota (duenioId) y su nombre de ms-duenio.
    // Si cualquiera de los dos no responde (circuito abierto o reintentos agotados) el turno se devuelve
    // igual, con "No disponible": el dato del duenio es secundario y no tiene que romper la consulta
    @Override
    public String obtenerNombreDuenio(Long mascotaId) {
        try {
            Long duenioId = mascotaService.findDuenioId(mascotaId);
            if (duenioId == null) {
                return DUENIO_NO_DISPONIBLE;
            }
            String nombreCompleto = duenioService.obtenerNombreCompleto(duenioId);
            return nombreCompleto != null ? nombreCompleto : DUENIO_NO_DISPONIBLE;
        } catch (ServicioNoDisponibleException e) {
            return DUENIO_NO_DISPONIBLE;
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<Turno> findByVeterinarioId(Long veterinarioId) {
        return turnoRepository.findByVeterinarioId(veterinarioId);
    }

    @Override
    @Transactional(readOnly = true)
    public List<Turno> findByMascotaId(Long mascotaId) {
        return turnoRepository.findByMascotaId(mascotaId);
    }

    @Override
    @Transactional
    public Turno save(Turno turno) {
        // La mascota y el veterinario viven en otros microservicios: se consultan por sus puertos
        if (!mascotaService.existsById(turno.getMascotaId())) {
            throw new MascotaNotFoundException(turno.getMascotaId());
        }
        if (!veterinarioService.existsById(turno.getVeterinarioId())) {
            throw new VeterinarioNotFoundException(turno.getVeterinarioId());
        }
        turnoRepository.findFirstByVeterinarioIdAndFechaAndHora(
                        turno.getVeterinarioId(), turno.getFecha(), turno.getHora())
                .ifPresent(conflicto -> {
                    throw new TurnoSuperpuestoException("El veterinario ya tiene el turno con id "
                            + conflicto.getId() + " el " + conflicto.getFecha() + " a las " + conflicto.getHora());
                });
        validarMaximoTurnosDelDia(turno);
        turno.setId(null);
        turno.setEstado(EstadoTurno.PENDIENTE);
        return turnoRepository.save(turno);
    }

    @Override
    @Transactional
    public Turno cancelar(Long id) {
        Turno turno = findById(id);
        turno.setEstado(EstadoTurno.CANCELADO);
        return turnoRepository.save(turno);
    }

    // Regla de negocio: un veterinario no puede tener mas de 8 turnos en el mismo dia.
    // El limite es por veterinario y por fecha, no global
    private void validarMaximoTurnosDelDia(Turno turno) {
        int turnosDelDia = turnoRepository.countByVeterinarioIdAndFecha(
                turno.getVeterinarioId(), turno.getFecha());
        if (turnosDelDia >= MAXIMO_TURNOS_POR_DIA) {
            throw new ReglaNegocioException(
                    "El veterinario ya tiene el máximo de turnos para ese día (8)");
        }
    }
}
