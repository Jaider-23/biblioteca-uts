package com.biblioteca.app.seguridad;

import java.util.Locale;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

import com.biblioteca.app.entidades.Rol;
import com.biblioteca.app.entidades.Usuario;
import com.biblioteca.app.repositorios.UsuarioRepository;

/**
 * Crea un administrador inicial únicamente cuando el operador configura
 * explícitamente APP_ADMIN_EMAIL y APP_ADMIN_PASSWORD.
 * Nunca sobrescribe contraseñas ni degrada roles existentes.
 */
@Configuration
public class AdminInitializer {

    @Bean
    public CommandLineRunner inicializarAdministrador(
            UsuarioRepository usuarios, PasswordEncoder encoder,
            @Value("${app.admin.email:}") String email,
            @Value("${app.admin.password:}") String password) {
        return args -> {
            String correo = email == null ? "" : email.trim().toLowerCase(Locale.ROOT);
            if (correo.isBlank() || password == null || password.isBlank()) {
                System.out.println("Bootstrap de administrador omitido: configure APP_ADMIN_EMAIL y APP_ADMIN_PASSWORD si necesita crear la cuenta inicial.");
                return;
            }
            if (password.length() < 12) {
                throw new IllegalStateException("APP_ADMIN_PASSWORD debe tener al menos 12 caracteres.");
            }
            if (usuarios.existsByCorreoIgnoreCase(correo)) {
                System.out.println("La cuenta indicada para bootstrap ya existe; no se modificó.");
                return;
            }
            Usuario admin = new Usuario();
            admin.setNombre("Administrador");
            admin.setApellido("Sistema");
            admin.setCorreo(correo);
            admin.setContrasena(encoder.encode(password));
            admin.setRol(Rol.ADMINISTRADOR);
            admin.setActivo(true);
            usuarios.save(admin);
            System.out.println("Cuenta administradora inicial creada.");
        };
    }
}
