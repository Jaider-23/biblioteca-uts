package com.biblioteca.app.servicios;

import java.time.LocalDate;
import com.biblioteca.app.entidades.EstadoReserva;
import com.biblioteca.app.entidades.Reserva;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.mongodb.core.mapping.event.BeforeConvertCallback;
import org.springframework.stereotype.Component;

@Component
public class PlazoRecogida implements BeforeConvertCallback<Reserva> {
    private final int dias;

    public PlazoRecogida(@Value("${app.reservas.dias-recogida:2}") int dias) {
        if (dias < 1) throw new IllegalArgumentException("El plazo debe ser positivo");
        this.dias = dias;
    }

    @Override
    public Reserva onBeforeConvert(Reserva reserva, String collection) {
        if (reserva.getEstado() == EstadoReserva.DISPONIBLE && reserva.getFechaLimiteRecogida() == null) {
            reserva.setFechaLimiteRecogida(LocalDate.now().plusDays(dias));
        }
        return reserva;
    }
}
