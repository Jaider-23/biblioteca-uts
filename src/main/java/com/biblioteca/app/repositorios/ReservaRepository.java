package com.biblioteca.app.repositorios;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.Reserva;
import com.biblioteca.app.entidades.EstadoReserva;
public interface ReservaRepository extends MongoRepository<Reserva,String> {
 List<Reserva> findByUsuarioIdOrderByFechaSolicitudDesc(String usuarioId);
 List<Reserva> findByLibroIdAndEstadoOrderByFechaSolicitudAsc(String libroId, EstadoReserva estado);
 List<Reserva> findByEjemplarIdAndEstado(String ejemplarId, EstadoReserva estado);
 List<Reserva> findByEstadoAndFechaLimiteRecogidaIsNull(EstadoReserva estado);
 List<Reserva> findByEstadoAndFechaLimiteRecogidaBefore(EstadoReserva estado, java.time.LocalDate fecha);
 boolean existsByUsuarioIdAndLibroIdAndEstado(String usuarioId, String libroId, EstadoReserva estado);
}

