package com.biblioteca.app.servicios;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.security.core.Authentication;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;

@Service
public class AuditoriaService {
    private final EventoAuditoriaRepository eventos;
    private final AvisoVencimientoRepository avisos;
    private final PrestamoRepository prestamos;
    private final int diasAvisoPrevio;

    public AuditoriaService(EventoAuditoriaRepository eventos, AvisoVencimientoRepository avisos,
            PrestamoRepository prestamos, @Value("${app.avisos.dias-previos:3}") int diasAvisoPrevio) {
        this.eventos = eventos; this.avisos = avisos; this.prestamos = prestamos; this.diasAvisoPrevio = Math.max(0, diasAvisoPrevio);
    }

    public void registrar(Authentication auth, String accion, String entidad, String entidadId, String detalle) {
        String actor = auth == null ? "sistema" : auth.getName();
        String rol = auth == null ? "SISTEMA" : auth.getAuthorities().stream()
                .map(a -> a.getAuthority().replace("ROLE_", "")).sorted().findFirst().orElse("USUARIO");
        registrar(actor, rol, accion, entidad, entidadId, detalle);
    }

    public void registrar(String actor, String rol, String accion, String entidad, String entidadId, String detalle) {
        EventoAuditoria evento = new EventoAuditoria();
        evento.setUsuario(actor == null || actor.isBlank() ? "sistema" : actor);
        evento.setRol(rol == null || rol.isBlank() ? "SISTEMA" : rol);
        evento.setFechaHora(LocalDateTime.now());
        evento.setAccion(accion); evento.setEntidad(entidad);
        evento.setEntidadId(entidadId); evento.setDetalle(detalle);
        eventos.save(evento);
    }

    /** Mantiene un aviso vigente por préstamo y tipo; el proceso es idempotente. */
    public void sincronizarAvisos() {
        LocalDate hoy = LocalDate.now();
        LocalDate limite = hoy.plusDays(diasAvisoPrevio);
        var activos = prestamos.findByEstadoOrderByFechaPrestamoDesc(EstadoPrestamo.ACTIVO);
        java.util.Set<String> idsActivos = activos.stream().map(Prestamo::getId).collect(java.util.stream.Collectors.toSet());
        var existentes = avisos.findAll();
        var porPrestamo = existentes.stream().filter(a -> a.getPrestamoId() != null)
                .collect(java.util.stream.Collectors.groupingBy(AvisoVencimiento::getPrestamoId));
        for (Prestamo prestamo : activos) {
            LocalDate vencimiento = prestamo.getFechaVencimiento();
            if (vencimiento == null) continue;
            String tipoActual = vencimiento.isBefore(hoy) ? "VENCIDO"
                    : (!vencimiento.isAfter(limite) ? "POR_VENCER" : null);
            var relacionados = porPrestamo.getOrDefault(prestamo.getId(), java.util.List.of());
            AvisoVencimiento aviso = null;
            for (AvisoVencimiento anterior : relacionados) {
                if (tipoActual != null && tipoActual.equals(anterior.getTipo())) {
                    aviso = anterior;
                } else if (!anterior.isLeido()) {
                    anterior.setLeido(true);
                    avisos.save(anterior);
                }
            }
            if (tipoActual == null) continue;
            if (aviso == null) aviso = new AvisoVencimiento();
            boolean nuevo = aviso.getId() == null;
            if (nuevo) aviso.setId(prestamo.getId() + "_" + tipoActual);
            boolean cambioFecha = !nuevo && !vencimiento.equals(aviso.getFechaVencimiento());
            if (!nuevo && !cambioFecha && java.util.Objects.equals(aviso.getUsuarioId(), prestamo.getUsuarioId())
                    && aviso.getMensaje() != null) continue;
            aviso.setPrestamoId(prestamo.getId()); aviso.setUsuarioId(prestamo.getUsuarioId());
            aviso.setTipo(tipoActual); aviso.setFechaVencimiento(vencimiento);
            if (nuevo) aviso.setFechaGeneracion(LocalDateTime.now());
            if (nuevo || cambioFecha) aviso.setLeido(false);
            aviso.setMensaje(tipoActual.equals("VENCIDO")
                    ? "El préstamo " + prestamo.getId() + " está vencido desde " + vencimiento + "."
                    : "El préstamo " + prestamo.getId() + " vence el " + vencimiento + ".");
            avisos.save(aviso);
        }
        // Cerrar avisos de préstamos que ya fueron devueltos.
        for (AvisoVencimiento aviso : existentes) {
            if (!idsActivos.contains(aviso.getPrestamoId()) && !aviso.isLeido()) {
                aviso.setLeido(true);
                avisos.save(aviso);
            }
        }
    }
}
