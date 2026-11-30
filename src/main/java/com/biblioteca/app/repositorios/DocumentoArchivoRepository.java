package com.biblioteca.app.repositorios;
import java.util.List;
import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.DocumentoArchivo;
public interface DocumentoArchivoRepository extends MongoRepository<DocumentoArchivo,String> {
 List<DocumentoArchivo> findByActivoTrue();
 List<DocumentoArchivo> findByIdentificadorContainingIgnoreCaseOrTituloContainingIgnoreCaseOrSerieContainingIgnoreCase(String identificador,String titulo,String serie);
 Optional<DocumentoArchivo> findByIdentificadorIgnoreCase(String identificador);
}
