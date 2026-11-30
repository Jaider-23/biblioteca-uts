package com.biblioteca.app.servicios;

import java.time.LocalDate;
import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.ReservaRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VencimientoReservas {
    private final ReservaRepository reservas;
    private final AuditoriaService auditoria;

    public VencimientoReservas(ReservaRepository reservas, AuditoriaService auditoria) {
        this.reservas = reservas;
        this.auditoria = auditoria;
    }

    @Scheduled(fixedDelay = 30000)
    @Transactional
    public void actualizar() {
        // Las asignaciones antiguas sin fecha reciben el plazo completo al migrar.
        reservas.findByEstadoAndFechaLimiteRecogidaIsNull(EstadoReserva.DISPONIBLE)
                .forEach(reservas::save);
        for (Reserva anterior : reservas.findByEstadoAndFechaLimiteRecogidaBefore(
                EstadoReserva.DISPONIBLE, LocalDate.now())) {
            String copia = anterior.getEjemplarId();
            anterior.setEstado(EstadoReserva.VENCIDA);
            anterior.setEjemplarId(null);
            reservas.save(anterior);
            auditoria.registrar((org.springframework.security.core.Authentication) null,
                    "RESERVA_VENCIDA", "RESERVA", anterior.getId(), "Fin del plazo de recogida");
            if (copia != null) {
                reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(anterior.getLibroId(), EstadoReserva.ACTIVA)
                        .stream().findFirst().ifPresent(siguiente -> {
                            siguiente.setEjemplarId(copia);
                            siguiente.setEstado(EstadoReserva.DISPONIBLE);
                            reservas.save(siguiente);
                        });
            }
        }
    }
}
