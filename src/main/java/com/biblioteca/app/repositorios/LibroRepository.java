package com.biblioteca.app.repositorios;
import java.util.List; import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.Libro;
public interface LibroRepository extends MongoRepository<Libro,String> {
 Optional<Libro> findByIsbnIgnoreCase(String isbn);
 List<Libro> findByActivoTrue();
 List<Libro> findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrIsbnContainingIgnoreCaseOrCategoriaContainingIgnoreCase(String titulo,String autor,String isbn,String categoria);
}