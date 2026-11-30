package com.biblioteca.app.controladores;

import java.util.Arrays;
import java.util.Locale;
import java.util.regex.Pattern;

import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import com.biblioteca.app.entidades.Rol;
import com.biblioteca.app.entidades.Usuario;
import com.biblioteca.app.repositorios.UsuarioRepository;
import com.biblioteca.app.servicios.AuditoriaService;

import jakarta.validation.Valid;

@Controller
public class UsuarioController {

    private static final Pattern PATRON_CORREO =
            Pattern.compile("^[A-Za-z0-9+_.-]+@[A-Za-z0-9.-]+\\.[A-Za-z]{2,}$");

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditoriaService auditoria;

    public UsuarioController(UsuarioRepository usuarioRepository,
                             PasswordEncoder passwordEncoder, AuditoriaService auditoria) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder; this.auditoria=auditoria;
    }

    // REGISTRO PUBLICO: cualquier visitante puede crear una cuenta LECTOR.
    @GetMapping("/registro")
    public String mostrarRegistro(Model model) {
        if (!model.containsAttribute("usuario")) {
            model.addAttribute("usuario", new Usuario());
        }
        return "registro";
    }

    @PostMapping("/registro")
    public String registrar(@ModelAttribute("usuario") Usuario formulario,
                            BindingResult resultado,
                            Model model,
                            RedirectAttributes redirectAttributes) {

        String nombre = limpiar(formulario.getNombre());
        String apellido = limpiar(formulario.getApellido());
        String correo = normalizarCorreo(formulario.getCorreo());
        String contrasena = formulario.getContrasena();

        formulario.setNombre(nombre);
        formulario.setApellido(apellido);
        formulario.setCorreo(correo);
        // El rol nunca se recibe del formulario público.
        formulario.setRol(Rol.LECTOR);
        formulario.setActivo(true);

        if (nombre.isBlank()) {
            resultado.rejectValue("nombre", "obligatorio", "El nombre es obligatorio.");
        }
        if (apellido.isBlank()) {
            resultado.rejectValue("apellido", "obligatorio", "El apellido es obligatorio.");
        }
        if (correo.isBlank()) {
            resultado.rejectValue("correo", "obligatorio", "El correo es obligatorio.");
        } else if (!PATRON_CORREO.matcher(correo).matches()) {
            resultado.rejectValue("correo", "invalido", "Ingrese un correo válido.");
        } else if (esCorreoAdministrador(correo)) {
            resultado.rejectValue("correo", "reservado", "Este correo está reservado para administración.");
        } else if (usuarioRepository.existsByCorreoIgnoreCase(correo)) {
            resultado.rejectValue("correo", "duplicado", "Este correo ya está registrado.");
        }
        if (contrasena == null || contrasena.length() < 6) {
            resultado.rejectValue("contrasena", "invalida", "La contraseña debe tener al menos 6 caracteres.");
        }

        if (resultado.hasErrors()) {
            return "registro";
        }

        formulario.setContrasena(passwordEncoder.encode(contrasena));
        usuarioRepository.save(formulario);
        auditoria.registrar(formulario.getCorreo(), "LECTOR", "LECTOR_REGISTRADO", "USUARIO", formulario.getId(), formulario.getCorreo());

        redirectAttributes.addFlashAttribute("registrado", true);
        return "redirect:/login?registrado";
    }

    // ADMINISTRACION DE USUARIOS (solo ADMINISTRADOR, protegida en SecurityConfig).
    @GetMapping("/usuarios/listar")
    public String listar(Model model) {
        model.addAttribute("usuarios", usuarioRepository.findAll());
        return "listar";
    }

    @GetMapping("/usuarios/formulario")
    public String formulario(Model model) {
        model.addAttribute("usuario", new Usuario());
        cargarRoles(model);
        return "formulario";
    }

    @PostMapping("/usuarios/guardar")
    public String guardar(@Valid @ModelAttribute("usuario") Usuario formulario,
                          BindingResult resultado,
                          Model model,
                          RedirectAttributes redirectAttributes, Authentication auth) {

        String id = formulario.getId();
        boolean esNuevo = id == null || id.isBlank();
        String correo = normalizarCorreo(formulario.getCorreo());
        Usuario existente = null;

        if (!esNuevo) {
            existente = usuarioRepository.findById(id).orElse(null);
            if (existente == null) {
                redirectAttributes.addFlashAttribute("mensajeError", "El usuario que intenta editar no existe.");
                return "redirect:/usuarios/listar";
            }
            if (esCorreoAdministrador(existente.getCorreo())) {
                redirectAttributes.addFlashAttribute("mensajeError", "Las cuentas administrativas reservadas no se pueden editar.");
                return "redirect:/usuarios/listar";
            }
        }

        Usuario usuarioCorreo = correo.isBlank() ? null
                : usuarioRepository.findByCorreoIgnoreCase(correo).orElse(null);
        if (usuarioCorreo != null && (esNuevo || !usuarioCorreo.getId().equals(id))) {
            resultado.rejectValue("correo", "duplicado", "Este correo ya está registrado.");
        }
        if (esCorreoAdministrador(correo)) {
            resultado.rejectValue("correo", "reservado", "Este correo está reservado para administración.");
        }
        if (formulario.getRol() == Rol.ADMINISTRADOR) {
            resultado.rejectValue("rol", "reservado", "El rol de administrador está reservado.");
        }
        if (esNuevo && (formulario.getContrasena() == null || formulario.getContrasena().isBlank())) {
            resultado.rejectValue("contrasena", "obligatoria", "La contraseña es obligatoria.");
        }

        if (resultado.hasErrors()) {
            cargarRoles(model);
            return "formulario";
        }

        Usuario guardar = esNuevo ? new Usuario() : existente;
        guardar.setNombre(limpiar(formulario.getNombre()));
        guardar.setApellido(limpiar(formulario.getApellido()));
        guardar.setCorreo(correo);
        guardar.setRol(formulario.getRol());
        guardar.setActivo(formulario.isActivo());

        if (esNuevo || (formulario.getContrasena() != null && !formulario.getContrasena().isBlank())) {
            guardar.setContrasena(passwordEncoder.encode(formulario.getContrasena()));
        }

        usuarioRepository.save(guardar);
        auditoria.registrar(auth, esNuevo ? "USUARIO_CREADO" : "USUARIO_ACTUALIZADO", "USUARIO", guardar.getId(), guardar.getCorreo() + " · " + guardar.getRol());
        redirectAttributes.addFlashAttribute("mensaje", "Usuario guardado correctamente.");
        return "redirect:/usuarios/listar";
    }

    @GetMapping("/usuarios/editar/{id}")
    public String editar(@PathVariable String id, Model model,
                         RedirectAttributes redirectAttributes) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("mensajeError", "Usuario no encontrado.");
            return "redirect:/usuarios/listar";
        }
        if (esCorreoAdministrador(usuario.getCorreo())) {
            redirectAttributes.addFlashAttribute("mensajeError", "Las cuentas administrativas reservadas no se pueden editar.");
            return "redirect:/usuarios/listar";
        }
        usuario.setContrasena("");
        model.addAttribute("usuario", usuario);
        cargarRoles(model);
        return "formulario";
    }

    @PostMapping("/usuarios/eliminar/{id}")
    public String eliminar(@PathVariable String id, RedirectAttributes redirectAttributes, Authentication auth) {
        Usuario usuario = usuarioRepository.findById(id).orElse(null);
        if (usuario == null) {
            redirectAttributes.addFlashAttribute("mensajeError", "Usuario no encontrado.");
        } else if (esCorreoAdministrador(usuario.getCorreo())) {
            redirectAttributes.addFlashAttribute("mensajeError", "No se pueden eliminar las cuentas administrativas.");
        } else {
            usuarioRepository.delete(usuario);
            auditoria.registrar(auth, "USUARIO_ELIMINADO", "USUARIO", id, usuario.getCorreo());
            redirectAttributes.addFlashAttribute("mensaje", "Usuario eliminado correctamente.");
        }
        return "redirect:/usuarios/listar";
    }

    private void cargarRoles(Model model) {
        model.addAttribute("roles", Arrays.stream(Rol.values())
                .filter(rol -> rol != Rol.ADMINISTRADOR)
                .toList());
    }

    private boolean esCorreoAdministrador(String correo) {
        String normalizado = normalizarCorreo(correo);
        return normalizado.equals("admin@gmail.com") || normalizado.equals("admin@correo.com")
                || normalizado.equals("admin@biblioteca.local");
    }

    private String normalizarCorreo(String correo) {
        return correo == null ? "" : correo.trim().toLowerCase(Locale.ROOT);
    }

    private String limpiar(String valor) {
        return valor == null ? "" : valor.trim();
    }
}