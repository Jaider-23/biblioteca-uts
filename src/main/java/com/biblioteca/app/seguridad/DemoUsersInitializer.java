package com.biblioteca.app.seguridad;

import java.text.Normalizer;
import java.util.Locale;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.annotation.Order;
import org.springframework.security.crypto.password.PasswordEncoder;
import com.biblioteca.app.entidades.Rol;
import com.biblioteca.app.entidades.Usuario;
import com.biblioteca.app.repositorios.UsuarioRepository;

/** Asegura las diez cuentas demo por rol sin modificar ni sobrescribir cuentas existentes. */
@Configuration
public class DemoUsersInitializer {
    @Bean
    @Order(0)
    CommandLineRunner crearUsuariosDePrueba(UsuarioRepository usuarios, PasswordEncoder encoder,
            @Value("${app.demo-users.enabled:false}") boolean habilitado,
            @Value("${app.demo-users.password:}") String clave) {
        return args -> {
            if (!habilitado) return;
            if (clave == null || clave.length() < 12)
                throw new IllegalStateException("La clave de demostración debe tener al menos 12 caracteres.");
            for (Rol rol : Rol.values()) {
                String correo = (rol == Rol.ADMINISTRADOR ? "admin" : slug(rol.name())) + "@biblioteca.local";
                if (!usuarios.existsByCorreoIgnoreCase(correo)) {
                    Usuario usuario = new Usuario(nombre(rol), "Demo", correo, encoder.encode(clave), rol, true);
                    usuarios.save(usuario);
                }
            }
            System.out.println("Se verificaron las cuentas locales de demostración por rol. Consulte el README y cambie las claves antes de cualquier despliegue.");
        };
    }

    private String slug(String valor) {
        return Normalizer.normalize(valor.toLowerCase(Locale.ROOT), Normalizer.Form.NFD)
                .replaceAll("\\p{M}", "").replace('_', '.');
    }
    private String nombre(Rol rol) {
        return switch (rol) {
            case ADMINISTRADOR -> "Administrador";
            case BIBLIOTECARIO -> "Bibliotecario";
            case CATALOGADOR -> "Catalogador";
            case AUXILIAR_PRESTAMOS -> "Auxiliar de préstamos";
            case ARCHIVISTA -> "Archivista";
            case ENCARGADO_RECURSOS_DIGITALES -> "Encargado de recursos digitales";
            case COORDINADOR -> "Coordinador";
            case DOCENTE -> "Docente";
            case INVESTIGADOR -> "Investigador";
            case LECTOR -> "Lector";
        };
    }
}

