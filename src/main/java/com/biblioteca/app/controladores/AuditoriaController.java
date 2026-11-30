package com.biblioteca.app.controladores;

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
public class AuditoriaController {
    private final EventoAuditoriaRepository eventos;
    private final AvisoVencimientoRepository avisos;
    private final UsuarioRepository usuarios;
    private final PrestamoRepository prestamos;
    private final EjemplarRepository ejemplares;
    private final LibroRepository libros;
    private final AuditoriaService auditoria;

    public AuditoriaController(EventoAuditoriaRepository eventos,AvisoVencimientoRepository avisos,
            UsuarioRepository usuarios,PrestamoRepository prestamos,EjemplarRepository ejemplares,
            LibroRepository libros,AuditoriaService auditoria){
        this.eventos=eventos;this.avisos=avisos;this.usuarios=usuarios;this.prestamos=prestamos;
        this.ejemplares=ejemplares;this.libros=libros;this.auditoria=auditoria;
    }

    @GetMapping("/auditoria")
    public String mostrar(Model model){
        auditoria.sincronizarAvisos();
        var listaAvisos = avisos.findAllByOrderByFechaGeneracionDesc();
        var idsUsuarios = listaAvisos.stream().map(AvisoVencimiento::getUsuarioId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        Map<String,String> nombres = usuarios.findAllById(idsUsuarios).stream().collect(Collectors.toMap(Usuario::getId,
                u -> u.getNombre()+" "+u.getApellido()+" ("+u.getCorreo()+")"));
        var idsPrestamos = listaAvisos.stream().map(AvisoVencimiento::getPrestamoId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        var relacionados = prestamos.findAllById(idsPrestamos);
        var idsCopias = relacionados.stream().map(Prestamo::getEjemplarId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        var copias = ejemplares.findAllById(idsCopias).stream()
                .collect(Collectors.toMap(Ejemplar::getId, java.util.function.Function.identity()));
        var idsLibros = copias.values().stream().map(Ejemplar::getLibroId)
                .filter(java.util.Objects::nonNull).collect(Collectors.toSet());
        var fichas = libros.findAllById(idsLibros).stream()
                .collect(Collectors.toMap(Libro::getId, java.util.function.Function.identity()));
        Map<String,String> prestamosDetalle = relacionados.stream().collect(Collectors.toMap(Prestamo::getId,p->{
            Ejemplar e = copias.get(p.getEjemplarId());
            Libro l = e == null ? null : fichas.get(e.getLibroId());
            return (l==null?"Material":l.getTitulo())+" · "+(e==null?"Ejemplar":e.getCodigo());},(a,b)->a));
        model.addAttribute("eventos",eventos.findAllByOrderByFechaHoraDesc());
        model.addAttribute("avisos",listaAvisos);
        model.addAttribute("nombresUsuarios",nombres);model.addAttribute("prestamosDetalle",prestamosDetalle);
        model.addAttribute("avisosNoLeidos",listaAvisos.stream().filter(a->!a.isLeido()).count());
        return "auditoria";
    }

    @PostMapping("/auditoria/avisos/{id}/leido")
    public String marcarLeido(@PathVariable String id,Authentication auth,RedirectAttributes flash){
        AvisoVencimiento aviso=avisos.findById(id).orElse(null);
        if(aviso==null) flash.addFlashAttribute("error","El aviso ya no existe.");
        else {aviso.setLeido(true);avisos.save(aviso);auditoria.registrar(auth,"AVISO_MARCADO_LEIDO","AVISO_VENCIMIENTO",id,"Aviso de préstamo "+aviso.getPrestamoId());flash.addFlashAttribute("mensaje","Aviso marcado como leído.");}
        return "redirect:/auditoria";
    }
}
