package com.biblioteca.app.controladores;

import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;

import org.springframework.dao.DuplicateKeyException;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.biblioteca.app.entidades.*;
import com.biblioteca.app.repositorios.*;
import com.biblioteca.app.servicios.AuditoriaService;
import org.springframework.security.core.Authentication;
import jakarta.validation.Valid;

@Controller
public class EjemplarController {
    private final EjemplarRepository ejemplares;
    private final LibroRepository libros;
    private final PrestamoRepository prestamos;
    private final AuditoriaService auditoria;

    public EjemplarController(EjemplarRepository e, LibroRepository l, PrestamoRepository p, AuditoriaService auditoria) {
        ejemplares = e; libros = l; prestamos = p; this.auditoria=auditoria;
    }

    @GetMapping("/ejemplares")
    public String listar(@RequestParam(required = false) String q,
                         @RequestParam(required = false) EstadoEjemplar estado, Model model) {
        var lista = ejemplares.findAll().stream()
                .filter(e -> q == null || q.isBlank()
                        || (e.getCodigo() != null && e.getCodigo().toLowerCase(Locale.ROOT).contains(q.trim().toLowerCase(Locale.ROOT)))
                        || (e.getUbicacion() != null && e.getUbicacion().toLowerCase(Locale.ROOT).contains(q.trim().toLowerCase(Locale.ROOT))))
                .filter(e -> estado == null || e.getEstado() == estado)
                .sorted(java.util.Comparator.comparing(Ejemplar::getCodigo, java.util.Comparator.nullsLast(String.CASE_INSENSITIVE_ORDER)))
                .toList();
        Map<String,String> titulos = libros.findAll().stream()
                .collect(Collectors.toMap(Libro::getId, Libro::getTitulo, (a,b) -> a));
        var todos = ejemplares.findAll();
        model.addAttribute("ejemplares", lista);
        model.addAttribute("titulos", titulos);
        model.addAttribute("q", q == null ? "" : q);
        model.addAttribute("estadoSeleccionado", estado == null ? "" : estado.name());
        model.addAttribute("estadosFiltro", EstadoEjemplar.values());
        model.addAttribute("total", todos.size());
        model.addAttribute("disponibles", todos.stream().filter(e -> e.getEstado() == EstadoEjemplar.DISPONIBLE).count());
        model.addAttribute("prestados", todos.stream().filter(e -> e.getEstado() == EstadoEjemplar.PRESTADO).count());
        model.addAttribute("noDisponibles", todos.stream().filter(e -> e.getEstado() == EstadoEjemplar.MANTENIMIENTO || e.getEstado() == EstadoEjemplar.PERDIDO).count());
        return "ejemplares";
    }

    @GetMapping("/ejemplares/nuevo")
    public String nuevo(Model model) {
        model.addAttribute("ejemplar", new Ejemplar()); cargar(model);
        return "ejemplar-formulario";
    }

    @GetMapping("/ejemplares/editar/{id}")
    public String editar(@PathVariable String id, Model model, RedirectAttributes redirect) {
        Ejemplar ejemplar = ejemplares.findById(id).orElse(null);
        if (ejemplar == null) { redirect.addFlashAttribute("error", "Ejemplar no encontrado."); return "redirect:/ejemplares"; }
        model.addAttribute("ejemplar", ejemplar); cargar(model);
        return "ejemplar-formulario";
    }

    @PostMapping("/ejemplares/guardar")
    public String guardar(@Valid @ModelAttribute Ejemplar ejemplar, BindingResult errors,
                          Model model, RedirectAttributes redirect, Authentication auth) {
        if (ejemplar.getId() != null && ejemplar.getId().isBlank()) ejemplar.setId(null);
        ejemplar.setCodigo(ejemplar.getCodigo() == null ? "" : ejemplar.getCodigo().trim().toUpperCase(Locale.ROOT));
        ejemplar.setUbicacion(ejemplar.getUbicacion() == null ? "" : ejemplar.getUbicacion().trim());
        if (ejemplar.getLibroId() == null || ejemplar.getLibroId().isBlank()
                || !libros.findById(ejemplar.getLibroId()).filter(Libro::isActivo).isPresent())
            errors.rejectValue("libroId", "invalido", "Seleccione una ficha bibliográfica activa.");

        Ejemplar duplicado = ejemplares.findByCodigoIgnoreCase(ejemplar.getCodigo()).orElse(null);
        if (duplicado != null && (ejemplar.getId() == null || !duplicado.getId().equals(ejemplar.getId())))
            errors.rejectValue("codigo", "duplicado", "El código ya está registrado; cada ejemplar debe tener uno único.");

        Ejemplar original = ejemplar.getId() == null ? null : ejemplares.findById(ejemplar.getId()).orElse(null);
        if (ejemplar.getId() != null && original == null) errors.reject("noExiste", "El ejemplar que intenta editar ya no existe.");
        if (original != null && prestamos.existsByEjemplarIdAndEstado(original.getId(), EstadoPrestamo.ACTIVO)) {
            ejemplar.setCodigo(original.getCodigo());
            ejemplar.setLibroId(original.getLibroId());
            ejemplar.setEstado(EstadoEjemplar.PRESTADO);
        } else if (ejemplar.getEstado() == EstadoEjemplar.PRESTADO) {
            errors.rejectValue("estado", "derivado", "El estado PRESTADO se asigna automáticamente al registrar un préstamo.");
        }
        if (errors.hasErrors()) { cargar(model); return "ejemplar-formulario"; }
        try {
            ejemplares.save(ejemplar);
            auditoria.registrar(auth, original == null ? "EJEMPLAR_CREADO" : "EJEMPLAR_ACTUALIZADO", "EJEMPLAR", ejemplar.getId(), ejemplar.getCodigo());
        } catch (DuplicateKeyException ex) {
            errors.rejectValue("codigo", "duplicado", "El código ya existe. Ingrese otro código único.");
            cargar(model); return "ejemplar-formulario";
        }
        redirect.addFlashAttribute("mensaje", "Ejemplar guardado correctamente.");
        return "redirect:/ejemplares";
    }

    @PostMapping("/ejemplares/eliminar/{id}")
    public String eliminar(@PathVariable String id, RedirectAttributes redirect, Authentication auth) {
        if (!ejemplares.existsById(id)) redirect.addFlashAttribute("error", "Ejemplar no encontrado.");
        else if (prestamos.existsByEjemplarIdAndEstado(id, EstadoPrestamo.ACTIVO)) redirect.addFlashAttribute("error", "No se puede eliminar un ejemplar con préstamo activo.");
        else { Ejemplar eliminado=ejemplares.findById(id).orElse(null); ejemplares.deleteById(id); auditoria.registrar(auth, "EJEMPLAR_ELIMINADO", "EJEMPLAR", id, eliminado == null ? "" : eliminado.getCodigo()); redirect.addFlashAttribute("mensaje", "Ejemplar eliminado."); }
        return "redirect:/ejemplares";
    }

    private void cargar(Model model) {
        model.addAttribute("libros", libros.findByActivoTrue());
        model.addAttribute("estados", new EstadoEjemplar[]{EstadoEjemplar.DISPONIBLE, EstadoEjemplar.MANTENIMIENTO, EstadoEjemplar.PERDIDO});
    }
}
