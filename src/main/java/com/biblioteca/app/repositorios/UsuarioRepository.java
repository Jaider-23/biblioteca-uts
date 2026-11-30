package com.biblioteca.app.repositorios;

import java.util.Optional;

import org.springframework.data.mongodb.repository.MongoRepository;

import com.biblioteca.app.entidades.Usuario;

public interface UsuarioRepository
        extends MongoRepository<Usuario, String> {

    Optional<Usuario> findByCorreo(String correo);

    Optional<Usuario> findByCorreoIgnoreCase(String correo);

    boolean existsByCorreo(String correo);

    boolean existsByCorreoIgnoreCase(String correo);
}