package com.biblioteca.app.repositorios;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.RecursoDigital;
public interface RecursoDigitalRepository extends MongoRepository<RecursoDigital,String> {
 List<RecursoDigital> findByActivoTrue();
 List<RecursoDigital> findByTituloContainingIgnoreCaseOrAutorContainingIgnoreCaseOrTipoContainingIgnoreCase(String titulo,String autor,String tipo);
}
