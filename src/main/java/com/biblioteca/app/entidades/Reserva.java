package com.biblioteca.app.entidades;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "reservas")
public class Reserva {
    @Id private String id;
    private String usuarioId;
    private String libroId;
    // Ejemplar asignado al lector cuando llega su turno.
    private String ejemplarId;
    private LocalDateTime fechaSolicitud = LocalDateTime.now();
    private LocalDate fechaLimiteRecogida;
    public LocalDate getFechaLimiteRecogida() { return fechaLimiteRecogida; }
    public void setFechaLimiteRecogida(LocalDate fecha) { fechaLimiteRecogida = fecha; }
    private LocalDate fechaCancelacion;
    private EstadoReserva estado = EstadoReserva.ACTIVA;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public String getLibroId() { return libroId; }
    public void setLibroId(String libroId) { this.libroId = libroId; }
    public String getEjemplarId() { return ejemplarId; }
    public void setEjemplarId(String ejemplarId) { this.ejemplarId = ejemplarId; }
    public LocalDateTime getFechaSolicitud() { return fechaSolicitud; }
    public void setFechaSolicitud(LocalDateTime fechaSolicitud) { this.fechaSolicitud = fechaSolicitud; }
    public LocalDate getFechaCancelacion() { return fechaCancelacion; }
    public void setFechaCancelacion(LocalDate fechaCancelacion) { this.fechaCancelacion = fechaCancelacion; }
    public EstadoReserva getEstado() { return estado; }
    public void setEstado(EstadoReserva estado) { this.estado = estado; }
}
