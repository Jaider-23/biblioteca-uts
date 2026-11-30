package com.biblioteca.app.repositorios;
import java.util.List; import java.util.Optional;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.Ejemplar; import com.biblioteca.app.entidades.EstadoEjemplar;
public interface EjemplarRepository extends MongoRepository<Ejemplar,String> {
 Optional<Ejemplar> findByCodigoIgnoreCase(String codigo);
 List<Ejemplar> findByLibroId(String libroId);
 List<Ejemplar> findByLibroIdAndEstado(String libroId, EstadoEjemplar estado);
 List<Ejemplar> findByEstado(EstadoEjemplar estado);
}