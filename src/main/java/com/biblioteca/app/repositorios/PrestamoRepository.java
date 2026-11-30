package com.biblioteca.app.repositorios;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.Prestamo; import com.biblioteca.app.entidades.EstadoPrestamo;
public interface PrestamoRepository extends MongoRepository<Prestamo,String> {
 List<Prestamo> findByUsuarioIdOrderByFechaPrestamoDesc(String usuarioId);
 List<Prestamo> findByEstadoOrderByFechaPrestamoDesc(EstadoPrestamo estado);
 boolean existsByEjemplarIdAndEstado(String ejemplarId, EstadoPrestamo estado);
}