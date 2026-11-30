package com.biblioteca.app;

import static org.mockito.Mockito.*;
import static org.junit.jupiter.api.Assertions.*;
import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.AuditoriaService;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.junit.jupiter.api.Test;

class CargaAuditoriaTest {
    @Test void sincronizarConAvisosVigentesNoRepiteLecturasNiEscrituras() {
        var prestamos = mock(PrestamoRepository.class);
        var avisos = mock(AvisoVencimientoRepository.class);
        List<Prestamo> activos = new ArrayList<>();
        List<AvisoVencimiento> existentes = new ArrayList<>();
        for (int i = 0; i < 42; i++) {
            var p = new Prestamo();
            p.setId("p" + i);
            p.setFechaVencimiento(LocalDate.now().minusDays(1));
            activos.add(p);
            var a = new AvisoVencimiento();
            a.setId(p.getId() + "_VENCIDO");
            a.setPrestamoId(p.getId());
            a.setTipo("VENCIDO");
            a.setFechaVencimiento(p.getFechaVencimiento());
            a.setMensaje("Préstamo vencido");
            existentes.add(a);
        }
        when(prestamos.findByEstadoOrderByFechaPrestamoDesc(EstadoPrestamo.ACTIVO)).thenReturn(activos);
        when(avisos.findAll()).thenReturn(existentes);
        var servicio = new AuditoriaService(mock(EventoAuditoriaRepository.class), avisos, prestamos, 3);
        servicio.sincronizarAvisos();
        verify(avisos).findAll();
        verifyNoMoreInteractions(avisos);
        activos.remove(0);
        servicio.sincronizarAvisos();
        assertTrue(existentes.get(0).isLeido());
        verify(avisos).save(existentes.get(0));
    }
}
