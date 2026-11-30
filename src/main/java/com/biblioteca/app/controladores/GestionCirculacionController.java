package com.biblioteca.app.controladores;

import java.time.LocalDate;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.AuditoriaService;

@Controller
public class GestionCirculacionController {
    private final ReservaRepository reservas;
    private final MultaRepository multas;
    private final UsuarioRepository usuarios;
    private final LibroRepository libros;
    private final EjemplarRepository ejemplares;
    private final AuditoriaService auditoria;

    public GestionCirculacionController(ReservaRepository reservas, MultaRepository multas,
            UsuarioRepository usuarios, LibroRepository libros, EjemplarRepository ejemplares, AuditoriaService auditoria) {
        this.reservas=reservas; this.multas=multas; this.usuarios=usuarios; this.libros=libros; this.ejemplares=ejemplares; this.auditoria=auditoria;
    }

    @GetMapping("/reservas")
    public String reservas(Model model) {
        var lista=reservas.findAll().stream().sorted(java.util.Comparator.comparing(Reserva::getFechaSolicitud, java.util.Comparator.nullsLast(java.util.Comparator.naturalOrder()))).toList();
        Map<String,String> nombres=usuarios.findAll().stream().collect(Collectors.toMap(Usuario::getId,
                u->u.getNombre()+" "+u.getApellido()+" ("+u.getCorreo()+")",(a,b)->a));
        Map<String,String> titulos=libros.findAll().stream().collect(Collectors.toMap(Libro::getId,Libro::getTitulo,(a,b)->a));
        Map<String,String> codigos=ejemplares.findAll().stream().collect(Collectors.toMap(Ejemplar::getId,Ejemplar::getCodigo,(a,b)->a));
        model.addAttribute("reservas",lista); model.addAttribute("nombresUsuarios",nombres);
        model.addAttribute("titulosLibros",titulos); model.addAttribute("codigosEjemplares",codigos);
        model.addAttribute("enEspera",lista.stream().filter(r->r.getEstado()==EstadoReserva.ACTIVA).count());
        model.addAttribute("listas",lista.stream().filter(r->r.getEstado()==EstadoReserva.DISPONIBLE).count());
        return "reservas";
    }

    @PostMapping("/reservas/{id}/cancelar")
    @org.springframework.transaction.annotation.Transactional
    public String cancelarReserva(@PathVariable String id, Authentication auth, RedirectAttributes flash) {
        Reserva r=reservas.findById(id).orElse(null);
        if(r==null || (r.getEstado()!=EstadoReserva.ACTIVA && r.getEstado()!=EstadoReserva.DISPONIBLE)) {
            flash.addFlashAttribute("error","La reserva no existe o ya fue cerrada.");
            return "redirect:/reservas";
        }
        String copia=r.getEjemplarId(); boolean estabaLista=r.getEstado()==EstadoReserva.DISPONIBLE;
        r.setEstado(EstadoReserva.CANCELADA); r.setFechaCancelacion(LocalDate.now()); r.setEjemplarId(null); reservas.save(r);
        auditoria.registrar(auth, "RESERVA_CANCELADA", "RESERVA", r.getId(), "Cancelación desde la gestión bibliotecaria");
        if(estabaLista && copia!=null) reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(r.getLibroId(),EstadoReserva.ACTIVA).stream().findFirst().ifPresent(s->{s.setEstado(EstadoReserva.DISPONIBLE);s.setEjemplarId(copia);reservas.save(s);});
        flash.addFlashAttribute("mensaje","Reserva cancelada; se actualizó el turno de la cola.");
        return "redirect:/reservas";
    }

    @GetMapping("/multas")
    public String multas(Model model) {
        var lista=multas.findAll().stream().sorted(java.util.Comparator.comparing(Multa::getFechaRegistro, java.util.Comparator.nullsLast(java.util.Comparator.reverseOrder()))).toList();
        Map<String,String> nombres=usuarios.findAll().stream().collect(Collectors.toMap(Usuario::getId,
                u->u.getNombre()+" "+u.getApellido()+" ("+u.getCorreo()+")",(a,b)->a));
        model.addAttribute("multas",lista); model.addAttribute("nombresUsuarios",nombres);
        model.addAttribute("pendientes",lista.stream().filter(m->m.getEstado()==EstadoMulta.PENDIENTE).count());
        model.addAttribute("sinConfigurar",lista.stream().filter(m->m.getEstado()==EstadoMulta.PENDIENTE_CONFIGURACION).count());
        return "multas";
    }

    @PostMapping("/multas/{id}/pagar")
    public String pagarMulta(@PathVariable String id, Authentication auth, RedirectAttributes flash) {
        Multa multa=multas.findById(id).orElse(null);
        if(multa==null) flash.addFlashAttribute("error","La multa no existe.");
        else if(multa.getEstado()!=EstadoMulta.PENDIENTE || multa.getValor()==null) flash.addFlashAttribute("error","Solo se pueden registrar pagos de multas con valor definido y estado pendiente.");
        else {
            multa.setEstado(EstadoMulta.PAGADA); multa.setFechaPago(LocalDate.now());
            multa.setRegistradoPagoPor(auth==null?"sistema":auth.getName()); multas.save(multa);
            auditoria.registrar(auth, "MULTA_PAGADA", "MULTA", multa.getId(), "Pago registrado por valor " + multa.getValor());
            flash.addFlashAttribute("mensaje","Pago registrado correctamente.");
        }
        return "redirect:/multas";
    }
}
