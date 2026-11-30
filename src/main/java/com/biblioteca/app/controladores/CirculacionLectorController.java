package com.biblioteca.app.controladores;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;
import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.AuditoriaService;

@Controller
public class CirculacionLectorController {
    private final UsuarioRepository usuarios;
    private final PrestamoRepository prestamos;
    private final EjemplarRepository ejemplares;
    private final LibroRepository libros;
    private final ReservaRepository reservas;
    private final MultaRepository multas;
    private final int maxRenovaciones, diasRenovacion, diasGracia;
    private final BigDecimal tarifaDiaria;
    private final String metodoCalculoMulta;
    private final AuditoriaService auditoria;

    public CirculacionLectorController(UsuarioRepository usuarios, PrestamoRepository prestamos,
            EjemplarRepository ejemplares, LibroRepository libros, ReservaRepository reservas,
            MultaRepository multas, AuditoriaService auditoria,
            @Value("${app.renovaciones.maximas:0}") int maxRenovaciones,
            @Value("${app.renovaciones.dias-adicionales:0}") int diasRenovacion,
            @Value("${app.multas.tarifa-diaria:}") String tarifaDiaria,
            @Value("${app.multas.dias-gracia:-1}") int diasGracia,
            @Value("${app.multas.metodo-computo:}") String metodoCalculoMulta) {
        this.usuarios=usuarios; this.prestamos=prestamos; this.ejemplares=ejemplares;
        this.libros=libros; this.reservas=reservas; this.multas=multas; this.auditoria=auditoria;
        this.maxRenovaciones=maxRenovaciones; this.diasRenovacion=diasRenovacion; this.diasGracia=diasGracia;
        BigDecimal tarifa=null;
        try { if (tarifaDiaria != null && !tarifaDiaria.isBlank()) tarifa=new BigDecimal(tarifaDiaria.trim()); }
        catch (NumberFormatException ignored) { }
        this.tarifaDiaria=tarifa != null && tarifa.signum() >= 0 ? tarifa : null;
        this.metodoCalculoMulta=metodoCalculoMulta==null?"":metodoCalculoMulta.trim().toUpperCase(Locale.ROOT);
    }

    @GetMapping("/mi-cuenta")
    public String cuenta(Authentication auth, Model model) {
        Usuario lector=usuarioActual(auth);
        var misPrestamos=prestamos.findByUsuarioIdOrderByFechaPrestamoDesc(lector.getId());
        var misReservas=reservas.findByUsuarioIdOrderByFechaSolicitudDesc(lector.getId());
        Map<String,String> titulos=libros.findAll().stream().collect(Collectors.toMap(Libro::getId,Libro::getTitulo,(a,b)->a));
        Map<String,String> materiales=ejemplares.findAll().stream().collect(Collectors.toMap(Ejemplar::getId,
                e -> titulos.getOrDefault(e.getLibroId(),"Libro no disponible")+" — Código: "+e.getCodigo(),(a,b)->a));
        model.addAttribute("lector",lector);
        model.addAttribute("prestamos",misPrestamos);
        model.addAttribute("reservas",misReservas);
        model.addAttribute("multas",multas.findByUsuarioIdOrderByFechaRegistroDesc(lector.getId()));
        model.addAttribute("materialesPorEjemplar",materiales);
        model.addAttribute("titulosLibros",titulos);
        return "mi-cuenta";
    }

    @PostMapping("/mi-cuenta/renovar/{id}")
    public String renovar(@PathVariable String id, Authentication auth, RedirectAttributes flash) {
        Usuario lector=usuarioActual(auth);
        Prestamo p=prestamos.findById(id).orElse(null);
        if (p==null || !lector.getId().equals(p.getUsuarioId()) || p.getEstado()!=EstadoPrestamo.ACTIVO) {
            flash.addFlashAttribute("error","El préstamo no existe, no te pertenece o ya está cerrado.");
        } else if (maxRenovaciones<=0 || diasRenovacion<=0) {
            registrarRenovacion(p,"RECHAZADA","Política de renovación sin configurar");
            flash.addFlashAttribute("error","La política de renovación aún no está configurada por la biblioteca.");
        } else if (p.getRenovaciones()>=maxRenovaciones) {
            registrarRenovacion(p,"RECHAZADA","Máximo de renovaciones alcanzado");
            flash.addFlashAttribute("error","Este préstamo alcanzó el máximo de renovaciones permitido.");
        } else if (reservas.existsByUsuarioIdAndLibroIdAndEstado(lector.getId(), ejemplares.findById(p.getEjemplarId()).map(Ejemplar::getLibroId).orElse(""), EstadoReserva.ACTIVA)) {
            registrarRenovacion(p,"RECHAZADA","Existe una reserva activa para el material");
            flash.addFlashAttribute("error","No se puede renovar porque existe una reserva activa del material.");
        } else if (reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(ejemplares.findById(p.getEjemplarId()).map(Ejemplar::getLibroId).orElse(""), EstadoReserva.ACTIVA).size()>0) {
            registrarRenovacion(p,"RECHAZADA","Hay lectores en espera para el material");
            flash.addFlashAttribute("error","No se puede renovar porque otro lector espera este material.");
        } else if (p.getFechaVencimiento()==null) {
            registrarRenovacion(p,"RECHAZADA","Fecha de vencimiento inválida");
            flash.addFlashAttribute("error","El préstamo no tiene una fecha de vencimiento válida.");
        } else {
            p.setFechaVencimiento(p.getFechaVencimiento().plusDays(diasRenovacion));
            p.setRenovaciones(p.getRenovaciones()+1);
            registrarRenovacion(p,"APROBADA","Nueva fecha de vencimiento: "+p.getFechaVencimiento());
            prestamos.save(p);
            auditoria.registrar(auth, "PRESTAMO_RENOVADO", "PRESTAMO", p.getId(), "Nueva fecha de vencimiento: " + p.getFechaVencimiento());
            flash.addFlashAttribute("mensaje","Préstamo renovado hasta el "+p.getFechaVencimiento()+".");
        }
        return "redirect:/mi-cuenta";
    }

    @PostMapping("/catalogo/{libroId}/reservar")
    public String reservar(@PathVariable String libroId, Authentication auth, RedirectAttributes flash) {
        Usuario lector=usuarioActual(auth);
        Libro libro=libros.findById(libroId).orElse(null);
        if (libro==null || !libro.isActivo()) flash.addFlashAttribute("error","El material no está disponible.");
        else if (reservas.existsByUsuarioIdAndLibroIdAndEstado(lector.getId(),libroId,EstadoReserva.ACTIVA)
                || reservas.existsByUsuarioIdAndLibroIdAndEstado(lector.getId(),libroId,EstadoReserva.DISPONIBLE)) flash.addFlashAttribute("error","Ya tienes una reserva vigente para este material.");
        else {
            var copiasDisponibles=ejemplares.findByLibroIdAndEstado(libroId,EstadoEjemplar.DISPONIBLE);
            var reservadas=reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(libroId,EstadoReserva.DISPONIBLE).stream()
                    .map(Reserva::getEjemplarId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
            boolean hayCopiaLibre=copiasDisponibles.stream().anyMatch(e -> !reservadas.contains(e.getId())
                    && !prestamos.existsByEjemplarIdAndEstado(e.getId(),EstadoPrestamo.ACTIVO));
            if (hayCopiaLibre) flash.addFlashAttribute("error","Hay ejemplares disponibles; no se requiere una reserva.");
            else {
                Reserva r=new Reserva(); r.setUsuarioId(lector.getId()); r.setLibroId(libroId); reservas.save(r);
                auditoria.registrar(auth, "RESERVA_CREADA", "RESERVA", r.getId(), "Reserva creada para " + libro.getTitulo());
                flash.addFlashAttribute("mensaje","Reserva registrada en el orden de solicitud.");
            }
        }
        return "redirect:/catalogo";
    }

    @PostMapping("/mi-cuenta/reservas/{id}/cancelar")
    @org.springframework.transaction.annotation.Transactional
    public String cancelarReserva(@PathVariable String id, Authentication auth, RedirectAttributes flash) {
        Usuario lector=usuarioActual(auth); Reserva r=reservas.findById(id).orElse(null);
        if (r==null || !lector.getId().equals(r.getUsuarioId()) || (r.getEstado()!=EstadoReserva.ACTIVA && r.getEstado()!=EstadoReserva.DISPONIBLE)) {
            flash.addFlashAttribute("error","No se puede cancelar esta reserva.");
        } else {
            EstadoReserva estadoAnterior=r.getEstado(); String ejemplarLiberado=r.getEjemplarId();
            r.setEstado(EstadoReserva.CANCELADA); r.setFechaCancelacion(LocalDate.now()); r.setEjemplarId(null); reservas.save(r);
            auditoria.registrar(auth, "RESERVA_CANCELADA", "RESERVA", r.getId(), "Reserva cancelada por su titular");
            if(estadoAnterior==EstadoReserva.DISPONIBLE && ejemplarLiberado!=null){
                reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(r.getLibroId(),EstadoReserva.ACTIVA).stream().findFirst().ifPresentOrElse(siguiente->{
                    siguiente.setEstado(EstadoReserva.DISPONIBLE); siguiente.setEjemplarId(ejemplarLiberado); reservas.save(siguiente);
                },()->{});
            }
            flash.addFlashAttribute("mensaje","Reserva cancelada.");
        }
        return "redirect:/mi-cuenta";
    }

    public void liquidarMultaSiAplica(Prestamo prestamo) {
        if (prestamo.getFechaVencimiento()==null || multas.existsByPrestamoId(prestamo.getId())) return;
        long diasTarde=ChronoUnit.DAYS.between(prestamo.getFechaVencimiento(),LocalDate.now());
        if (diasTarde<=0) return;
        Multa multa=new Multa(); multa.setPrestamoId(prestamo.getId()); multa.setUsuarioId(prestamo.getUsuarioId());
        multa.setMotivo("Devolución tardía: "+diasTarde+" día(s).");
        if (tarifaDiaria==null || diasGracia<0 || !"CALENDARIO".equals(metodoCalculoMulta)) { multa.setEstado(EstadoMulta.PENDIENTE_CONFIGURACION); }
        else {
            long diasFacturables=Math.max(0,diasTarde-diasGracia);
            if(diasFacturables==0)return;
            multa.setValor(tarifaDiaria.multiply(BigDecimal.valueOf(diasFacturables))); multa.setEstado(EstadoMulta.PENDIENTE);
        }
        multas.save(multa);
        auditoria.registrar(null, "MULTA_GENERADA", "MULTA", multa.getId(), multa.getMotivo());
    }

    private Usuario usuarioActual(Authentication auth) {
        String correo=auth.getName().trim().toLowerCase(Locale.ROOT);
        return usuarios.findByCorreoIgnoreCase(correo).orElseThrow();
    }

    private void registrarRenovacion(Prestamo prestamo,String resultado,String detalle){
        prestamo.getHistorialRenovaciones().add(LocalDate.now()+" | "+resultado+" | "+detalle);
        prestamos.save(prestamo);
    }
}
