package com.biblioteca.app.controladores;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.LibroRepository;
import com.biblioteca.app.repositorios.EjemplarRepository;
import com.biblioteca.app.repositorios.PrestamoRepository;
import com.biblioteca.app.repositorios.ReservaRepository;
import com.biblioteca.app.servicios.AuditoriaService;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;

@Controller
public class LibroController {
    private final LibroRepository libros;
    private final EjemplarRepository ejemplares;
    private final PrestamoRepository prestamos;
    private final ReservaRepository reservas;
    private final AuditoriaService auditoria;

    public LibroController(LibroRepository l, EjemplarRepository e, PrestamoRepository p, ReservaRepository r, AuditoriaService auditoria) {
        libros = l; ejemplares = e; prestamos = p; reservas = r; this.auditoria=auditoria;
    }

    @GetMapping("/catalogo")
    public String catalogo(@RequestParam(required = false) String q,
            @RequestParam(defaultValue = "") String titulo, @RequestParam(defaultValue = "") String autor,
            @RequestParam(defaultValue = "") String isbn, @RequestParam(defaultValue = "") String categoria, Model m) {
        List<Libro> lista = (q == null || q.isBlank()) ? libros.findByActivoTrue()
                : libros.findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrIsbnContainingIgnoreCaseOrCategoriaContainingIgnoreCase(q, q, q, q)
                    .stream().filter(Libro::isActivo).toList();
        lista = lista.stream().filter(l -> coincide(l.getTitulo(), titulo)
                && coincide(l.getAutor(), autor) && coincide(l.getIsbn(), isbn)
                && coincide(l.getCategoria(), categoria)).toList();
        m.addAttribute("titulo", titulo);
        m.addAttribute("autor", autor);
        m.addAttribute("isbn", isbn);
        m.addAttribute("categoria", categoria);
        var prestamosActivos = prestamos.findAll().stream()
                .filter(p -> p.getEstado() == EstadoPrestamo.ACTIVO)
                .map(Prestamo::getEjemplarId).collect(Collectors.toSet());
        var copiasReservadas = reservas.findAll().stream().filter(r -> r.getEstado() == EstadoReserva.DISPONIBLE)
                .map(Reserva::getEjemplarId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<String, Long> disponibles = ejemplares.findAll().stream()
                .filter(e -> e.getEstado() == EstadoEjemplar.DISPONIBLE && !prestamosActivos.contains(e.getId()) && !copiasReservadas.contains(e.getId()))
                .collect(Collectors.groupingBy(Ejemplar::getLibroId, Collectors.counting()));
        m.addAttribute("libros", lista); m.addAttribute("q", q == null ? "" : q);
        m.addAttribute("disponiblesPorLibro", disponibles);
        return "catalogo";
    }

    private boolean coincide(String valor, String filtro) {
        return filtro.isBlank() || valor != null && valor.toLowerCase(java.util.Locale.ROOT)
                .contains(filtro.strip().toLowerCase(java.util.Locale.ROOT));
    }

    @GetMapping({"/catalogo/disponibilidad", "/catalogo/gestionar"})
    public String disponibilidad(@RequestParam String libroId, Model m, RedirectAttributes r) {
        Libro libro = libros.findById(libroId).orElse(null);
        if (libro == null || !libro.isActivo()) { r.addFlashAttribute("error", "La ficha bibliográfica no existe."); return "redirect:/catalogo"; }
        var copias = ejemplares.findByLibroId(libroId);
        var idsConPrestamoActivo = prestamos.findAll().stream()
                .filter(p -> p.getEstado() == EstadoPrestamo.ACTIVO)
                .map(Prestamo::getEjemplarId).collect(Collectors.toSet());
        var idsReservados = reservas.findByLibroIdAndEstadoOrderByFechaSolicitudAsc(libroId,EstadoReserva.DISPONIBLE).stream()
                .map(Reserva::getEjemplarId).filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        long disponibles = copias.stream().filter(e -> e.getEstado() == EstadoEjemplar.DISPONIBLE && !idsConPrestamoActivo.contains(e.getId()) && !idsReservados.contains(e.getId())).count();
        long prestados = copias.stream().filter(e -> e.getEstado() == EstadoEjemplar.PRESTADO || idsConPrestamoActivo.contains(e.getId())).count();
        long noDisponibles = copias.stream().filter(e -> e.getEstado() == EstadoEjemplar.MANTENIMIENTO || e.getEstado() == EstadoEjemplar.PERDIDO).count();
        var inconsistencias = copias.stream().filter(e ->
                (e.getEstado() == EstadoEjemplar.DISPONIBLE && idsConPrestamoActivo.contains(e.getId()))
                || (e.getEstado() == EstadoEjemplar.PRESTADO && !idsConPrestamoActivo.contains(e.getId())))
                .toList();
        m.addAttribute("libro", libro); m.addAttribute("ejemplares", copias);
        m.addAttribute("disponibles", disponibles); m.addAttribute("prestados", prestados);
        m.addAttribute("noDisponibles", noDisponibles); m.addAttribute("inconsistencias", inconsistencias);
        m.addAttribute("idsConPrestamoActivo", idsConPrestamoActivo);
        m.addAttribute("idsReservados", idsReservados);
        return "disponibilidad";
    }

    @GetMapping("/libros/nuevo")
    public String nuevo(Model m) { m.addAttribute("libro", new Libro()); return "libro-formulario"; }

    @GetMapping("/libros/editar/{id}")
    public String editar(@PathVariable String id, Model m, RedirectAttributes r) {
        Libro l = libros.findById(id).orElse(null);
        if (l == null) { r.addFlashAttribute("error", "Libro no encontrado."); return "redirect:/catalogo"; }
        m.addAttribute("libro", l); return "libro-formulario";
    }

    @PostMapping("/libros/guardar")
    public String guardar(@Valid @ModelAttribute Libro libro, BindingResult br, Model m, RedirectAttributes r, Authentication auth) {
        libro.setTitulo(limpiar(libro.getTitulo())); libro.setAutor(limpiar(libro.getAutor()));
        libro.setIsbn(limpiar(libro.getIsbn())); libro.setCategoria(limpiar(libro.getCategoria()));
        if (libro.getIsbn().isBlank()) libro.setIsbn(null);
        boolean edicion = libro.getId() != null && !libro.getId().isBlank();
        Libro original = null;
        if (edicion) { original = libros.findById(libro.getId()).orElse(null); if (original == null) { r.addFlashAttribute("error", "El libro que intenta editar no existe."); return "redirect:/catalogo"; } }
        else libro.setId(null);
        if (libro.getIsbn() != null) {
            Libro otro = libros.findByIsbnIgnoreCase(libro.getIsbn()).orElse(null);
            if (otro != null && (!edicion || !otro.getId().equals(original.getId()))) br.rejectValue("isbn", "duplicado", "Ya existe un libro con ese ISBN.");
        }
        if (libro.getAnioPublicacion() != null && (libro.getAnioPublicacion() < 0 || libro.getAnioPublicacion() > java.time.Year.now().getValue())) br.rejectValue("anioPublicacion", "rango", "El año no es válido.");
        if (br.hasErrors()) return "libro-formulario";
        if (edicion) libro.setActivo(original.isActivo());
        libros.save(libro);
        auditoria.registrar(auth, edicion ? "LIBRO_ACTUALIZADO" : "LIBRO_CREADO", "LIBRO", libro.getId(), libro.getTitulo());
        r.addFlashAttribute("mensaje", edicion ? "Libro actualizado correctamente." : "Libro registrado correctamente.");
        return "redirect:/catalogo";
    }

    @PostMapping("/libros/eliminar/{id}")
    public String desactivar(@PathVariable String id, RedirectAttributes r, Authentication auth) {
        Libro l = libros.findById(id).orElse(null);
        if (l == null) r.addFlashAttribute("error", "Libro no encontrado.");
        else if (!ejemplares.findByLibroId(id).isEmpty()) { l.setActivo(false); libros.save(l); auditoria.registrar(auth, "LIBRO_DESACTIVADO", "LIBRO", id, l.getTitulo()); r.addFlashAttribute("mensaje", "Libro desactivado; conserva su historial."); }
        else { libros.delete(l); auditoria.registrar(auth, "LIBRO_ELIMINADO", "LIBRO", id, l.getTitulo()); r.addFlashAttribute("mensaje", "Libro eliminado."); }
        return "redirect:/catalogo";
    }
    private String limpiar(String s) { return s == null ? "" : s.trim(); }
}
