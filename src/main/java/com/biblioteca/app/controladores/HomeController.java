package com.biblioteca.app.controladores;

import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import com.biblioteca.app.entidades.EstadoEjemplar;
import com.biblioteca.app.entidades.EstadoMulta;
import com.biblioteca.app.entidades.EstadoPrestamo;
import com.biblioteca.app.repositorios.*;

@Controller
public class HomeController {
    private final LibroRepository libros;
    private final EjemplarRepository ejemplares;
    private final PrestamoRepository prestamos;
    private final UsuarioRepository usuarios;
    private final MultaRepository multas;

    public HomeController(LibroRepository libros, EjemplarRepository ejemplares, PrestamoRepository prestamos,
            UsuarioRepository usuarios, MultaRepository multas) {
        this.libros = libros; this.ejemplares = ejemplares; this.prestamos = prestamos;
        this.usuarios = usuarios; this.multas = multas;
    }

    @GetMapping("/") public String inicio(){return "index";}
    @GetMapping("/login") public String login(){return "login";}
    @GetMapping("/home") public String home(Model model){
        model.addAttribute("totalTitulos", libros.findByActivoTrue().size());
        model.addAttribute("totalEjemplares", ejemplares.count());
        model.addAttribute("disponibles", ejemplares.findByEstado(EstadoEjemplar.DISPONIBLE).size());
        model.addAttribute("prestamosActivos", prestamos.findByEstadoOrderByFechaPrestamoDesc(EstadoPrestamo.ACTIVO).size());
        model.addAttribute("totalUsuarios", usuarios.count());
        model.addAttribute("multasPendientes", multas.findAll().stream().filter(m -> m.getEstado() == EstadoMulta.PENDIENTE).count());
        return "home";
    }
}
