package com.biblioteca.app.controladores;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeParseException;
import java.util.Comparator;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.data.mongodb.core.MongoTemplate;
import org.springframework.data.mongodb.core.query.Criteria;
import org.springframework.data.mongodb.core.query.Query;
import org.springframework.data.mongodb.core.query.Update;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.AuditoriaService;

@Controller
public class PrestamoController {
    private final PrestamoRepository prestamos;
    private final EjemplarRepository ejemplares;
    private final UsuarioRepository usuarios;
    private final LibroRepository libros;
    private final ReservaRepository reservas;
    private final CirculacionLectorController circulacionLector;
    private final MongoTemplate mongo;
    private final AuditoriaService auditoria;

    public PrestamoController(PrestamoRepository p, EjemplarRepository e,
            UsuarioRepository u, LibroRepository l, ReservaRepository r,
            CirculacionLectorController circulacionLector, MongoTemplate mongo, AuditoriaService auditoria) {
        prestamos = p; ejemplares = e; usuarios = u; libros = l; reservas = r;
        this.circulacionLector = circulacionLector; this.mongo = mongo; this.auditoria = auditoria;
    }

    @GetMapping("/prestamos")
    public String listar(Model model) {
        var listaPrestamos = prestamos.findAll().stream()
                .sorted(Comparator.comparing(Prestamo::getFechaPrestamo,
                        Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();
        var listaUsuarios = usuarios.findAll();
        var listaEjemplares = ejemplares.findAll();
        var listaLibros = libros.findAll();
        Map<String,String> nombresUsuarios = listaUsuarios.stream().collect(Collectors.toMap(
                Usuario::getId, u -> u.getNombre()+" "+u.getApellido()+" ("+u.getCorreo()+")", (a,b)->a));
        Map<String,String> titulosLibros = listaLibros.stream().collect(Collectors.toMap(
                Libro::getId, Libro::getTitulo, (a,b)->a));
        Map<String,String> materialesPorEjemplar = listaEjemplares.stream().collect(Collectors.toMap(
                Ejemplar::getId, e -> titulosLibros.getOrDefault(e.getLibroId(), "Libro no disponible")+" — "+e.getCodigo(), (a,b)->a));
        model.addAttribute("prestamos", listaPrestamos);
        model.addAttribute("nombresUsuarios", nombresUsuarios);
        model.addAttribute("titulosLibros", titulosLibros);
        model.addAttribute("materialesPorEjemplar", materialesPorEjemplar);
        model.addAttribute("reservasDisponibles", reservas.findAll().stream()
                .filter(r -> r.getEstado() == EstadoReserva.DISPONIBLE).toList());
        model.addAttribute("activos", listaPrestamos.stream().filter(p -> p.getEstado()==EstadoPrestamo.ACTIVO).count());
        model.addAttribute("cerrados", listaPrestamos.stream().filter(p -> p.getEstado()==EstadoPrestamo.DEVUELTO).count());
        return "prestamos";
    }

    @GetMapping("/prestamos/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("usuarios", usuarios.findAll().stream().filter(Usuario::isActivo).toList());
        model.addAttribute("ejemplaresDisponibles", ejemplares.findByEstado(EstadoEjemplar.DISPONIBLE).stream()
                .filter(e -> !prestamos.existsByEjemplarIdAndEstado(e.getId(), EstadoPrestamo.ACTIVO)).toList());
        model.addAttribute("libros", libros.findAll().stream().collect(Collectors.toMap(Libro::getId, Libro::getTitulo, (a,b)->a)));
        model.addAttribute("fechaMinima", LocalDate.now().plusDays(1));
        return "prestamo-formulario";
    }

    @Transactional
    @PostMapping("/prestamos/guardar")
    public String guardar(@RequestParam String usuarioId, @RequestParam String ejemplarId,
            @RequestParam String fechaVencimiento, Authentication auth, RedirectAttributes redirect) {
        Usuario usuario = usuarios.findById(usuarioId).orElse(null);
        if (usuario == null || !usuario.isActivo()) {
            redirect.addFlashAttribute("error", "El usuario no existe o está inactivo.");
            return "redirect:/prestamos/nuevo";
        }
        Ejemplar ejemplar = ejemplares.findById(ejemplarId).orElse(null);
        if (ejemplar == null || ejemplar.getEstado() != EstadoEjemplar.DISPONIBLE
                || prestamos.existsByEjemplarIdAndEstado(ejemplarId, EstadoPrestamo.ACTIVO)) {
            redirect.addFlashAttribute("error", "El ejemplar no está disponible para préstamo.");
            return "redirect:/prestamos/nuevo";
        }
        Libro libro = libros.findById(ejemplar.getLibroId()).orElse(null);
        if (libro == null || !libro.isActivo()) {
            redirect.addFlashAttribute("error", "La ficha bibliográfica asociada no está activa.");
            return "redirect:/prestamos/nuevo";
        }
        var reservasListas = reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(libro.getId(), EstadoReserva.DISPONIBLE);
        Reserva reservaDeEstaCopia = reservasListas.stream().filter(r -> ejemplarId.equals(r.getEjemplarId())).findFirst().orElse(null);
        if (reservaDeEstaCopia != null && reservaDeEstaCopia.getFechaLimiteRecogida() != null
                && reservaDeEstaCopia.getFechaLimiteRecogida().isBefore(java.time.LocalDate.now())) {
            redirect.addFlashAttribute("error", "El plazo de recogida venció. La cola se actualizará en unos segundos.");
            return "redirect:/prestamos/nuevo";
        }
        if (reservaDeEstaCopia != null && !reservaDeEstaCopia.getUsuarioId().equals(usuarioId)) {
            redirect.addFlashAttribute("error", "Este ejemplar está reservado y asignado al lector que sigue en la cola.");
            return "redirect:/prestamos/nuevo";
        }
        if (reservaDeEstaCopia == null) {
            Reserva primeroEnEspera = reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(libro.getId(), EstadoReserva.ACTIVA)
                    .stream().findFirst().orElse(null);
            if (primeroEnEspera != null && !primeroEnEspera.getUsuarioId().equals(usuarioId)) {
                redirect.addFlashAttribute("error", "Hay un lector anterior en la cola de reservas. Debe atenderse primero.");
                return "redirect:/prestamos/nuevo";
            }
        }
        LocalDate vencimiento;
        try { vencimiento = LocalDate.parse(fechaVencimiento); }
        catch (DateTimeParseException ex) {
            redirect.addFlashAttribute("error", "La fecha de vencimiento no es válida.");
            return "redirect:/prestamos/nuevo";
        }
        if (!vencimiento.isAfter(LocalDate.now())) {
            redirect.addFlashAttribute("error", "La fecha de vencimiento debe ser posterior a hoy.");
            return "redirect:/prestamos/nuevo";
        }

        // Actualización condicional dentro de la transacción: impide asignar una copia ya tomada.
        var toma = mongo.updateFirst(Query.query(Criteria.where("id").is(ejemplarId)
                        .and("estado").is(EstadoEjemplar.DISPONIBLE)),
                new Update().set("estado", EstadoEjemplar.PRESTADO), Ejemplar.class);
        if (toma.getModifiedCount() != 1) {
            redirect.addFlashAttribute("error", "La copia acaba de ser asignada. Actualice la lista e intente con otra.");
            return "redirect:/prestamos/nuevo";
        }
        Prestamo prestamo = new Prestamo();
        prestamo.setUsuarioId(usuario.getId());
        prestamo.setEjemplarId(ejemplar.getId());
        prestamo.setFechaPrestamo(LocalDate.now());
        prestamo.setFechaVencimiento(vencimiento);
        prestamo.setEstado(EstadoPrestamo.ACTIVO);
        prestamo.setRegistradoPor(auth == null ? "sistema" : auth.getName());
        prestamos.save(prestamo);
        auditoria.registrar(auth, "PRESTAMO_CREADO", "PRESTAMO", prestamo.getId(), "Usuario " + usuario.getCorreo() + "; ejemplar " + ejemplar.getCodigo() + "; vence " + vencimiento);
        if (reservaDeEstaCopia != null) {
            reservaDeEstaCopia.setEstado(EstadoReserva.ATENDIDA); reservas.save(reservaDeEstaCopia);
        } else {
            reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(libro.getId(), EstadoReserva.ACTIVA).stream()
                    .filter(r -> r.getUsuarioId().equals(usuarioId)).findFirst().ifPresent(r -> { r.setEstado(EstadoReserva.ATENDIDA); reservas.save(r); });
        }
        redirect.addFlashAttribute("mensaje", "Préstamo registrado correctamente.");
        return "redirect:/prestamos";
    }

    @Transactional
    @PostMapping("/prestamos/devolver/{id}")
    public String devolver(@PathVariable String id, Authentication auth, RedirectAttributes redirect) {
        Prestamo prestamo = prestamos.findById(id).orElse(null);
        if (prestamo == null || prestamo.getEstado() != EstadoPrestamo.ACTIVO) {
            redirect.addFlashAttribute("error", "El préstamo no existe o ya fue cerrado.");
            return "redirect:/prestamos";
        }
        Ejemplar ejemplar = ejemplares.findById(prestamo.getEjemplarId()).orElse(null);
        if (ejemplar == null || ejemplar.getEstado() != EstadoEjemplar.PRESTADO) {
            redirect.addFlashAttribute("error", "No se puede cerrar el préstamo: el estado del ejemplar no es coherente.");
            return "redirect:/prestamos";
        }
        prestamo.setFechaDevolucion(LocalDate.now());
        prestamo.setEstado(EstadoPrestamo.DEVUELTO);
        prestamo.setRegistradoPor(auth == null ? "sistema" : auth.getName());
        prestamos.save(prestamo);
        auditoria.registrar(auth, "DEVOLUCION_REGISTRADA", "PRESTAMO", prestamo.getId(), "Devolución de ejemplar " + ejemplar.getCodigo() + " registrada el " + prestamo.getFechaDevolucion());
        circulacionLector.liquidarMultaSiAplica(prestamo);
        ejemplar.setEstado(EstadoEjemplar.DISPONIBLE);
        ejemplares.save(ejemplar);
        Reserva siguiente = reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(ejemplar.getLibroId(), EstadoReserva.ACTIVA)
                .stream().findFirst().orElse(null);
        if (siguiente != null) {
            siguiente.setEstado(EstadoReserva.DISPONIBLE);
            siguiente.setEjemplarId(ejemplar.getId());
            reservas.save(siguiente);
            redirect.addFlashAttribute("mensaje", "Devolución registrada. La copia quedó apartada para el siguiente lector en la cola de reservas.");
        } else {
            redirect.addFlashAttribute("mensaje", "Devolución registrada correctamente. La copia quedó disponible.");
        }
        return "redirect:/prestamos";
    }
}

