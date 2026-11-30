package com.biblioteca.app.repositorios;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.AvisoVencimiento;

public interface AvisoVencimientoRepository extends MongoRepository<AvisoVencimiento, String> {
    boolean existsByPrestamoIdAndTipo(String prestamoId, String tipo);
    java.util.Optional<AvisoVencimiento> findByPrestamoIdAndTipo(String prestamoId, String tipo);
    List<AvisoVencimiento> findAllByOrderByFechaGeneracionDesc();
}
