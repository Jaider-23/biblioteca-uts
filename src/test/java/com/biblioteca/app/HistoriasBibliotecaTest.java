package com.biblioteca.app;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import com.biblioteca.app.controladores.LibroController;
import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.*;
import java.time.LocalDate;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.ui.ExtendedModelMap;

class HistoriasBibliotecaTest {
    @Test void combinaFiltrosDeCatalogo() {
        Libro a = new Libro(); a.setAutor("Ana"); a.setCategoria("Historia");
        Libro b = new Libro(); b.setAutor("Ana"); b.setCategoria("Arte");
        LibroRepository libros = mock(LibroRepository.class);
        when(libros.findByActivoTrue()).thenReturn(List.of(a, b));
        var controlador = new LibroController(libros, mock(EjemplarRepository.class),
                mock(PrestamoRepository.class), mock(ReservaRepository.class), mock(AuditoriaService.class));
        var modelo = new ExtendedModelMap();
        controlador.catalogo(null, "", "ANA", "", "hist", modelo);
        assertEquals(List.of(a), modelo.get("libros"));
        controlador.catalogo(null, "", "ANA", "", "Ciencias", modelo);
        assertEquals(List.of(), modelo.get("libros"));
    }

    @Test void plazoDesdeAsignacionSinProrrogaAlGuardar() {
        var politica = new PlazoRecogida(2);
        var reserva = new Reserva();
        politica.onBeforeConvert(reserva, "reservas");
        assertNull(reserva.getFechaLimiteRecogida());
        reserva.setEstado(EstadoReserva.DISPONIBLE);
        politica.onBeforeConvert(reserva, "reservas");
        assertEquals(LocalDate.now().plusDays(2), reserva.getFechaLimiteRecogida());
        reserva.setFechaLimiteRecogida(LocalDate.now());
        politica.onBeforeConvert(reserva, "reservas");
        assertEquals(LocalDate.now(), reserva.getFechaLimiteRecogida());
    }

    @Test void venceYAsignaAlPrimerLectorEnEspera() {
        var reservas = mock(ReservaRepository.class);
        var anterior = new Reserva(); anterior.setLibroId("l"); anterior.setEjemplarId("e");
        anterior.setEstado(EstadoReserva.DISPONIBLE);
        var siguiente = new Reserva();
        when(reservas.findByEstadoAndFechaLimiteRecogidaBefore(EstadoReserva.DISPONIBLE, LocalDate.now()))
                .thenReturn(List.of(anterior));
        when(reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc("l", EstadoReserva.ACTIVA))
                .thenReturn(List.of(siguiente));
        new VencimientoReservas(reservas, mock(AuditoriaService.class)).actualizar();
        assertEquals(EstadoReserva.VENCIDA, anterior.getEstado());
        assertNull(anterior.getEjemplarId());
        assertEquals("e", siguiente.getEjemplarId());
        assertEquals(EstadoReserva.DISPONIBLE, siguiente.getEstado());
        verify(reservas).save(anterior);
        verify(reservas).save(siguiente);
    }
}
