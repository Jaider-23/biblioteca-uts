package com.biblioteca.app.repositorios;
import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.Multa;
public interface MultaRepository extends MongoRepository<Multa,String> {
 List<Multa> findByUsuarioIdOrderByFechaRegistroDesc(String usuarioId);
 boolean existsByPrestamoId(String prestamoId);
}
