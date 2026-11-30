package com.biblioteca.app.repositorios;

import java.util.List;
import org.springframework.data.mongodb.repository.MongoRepository;
import com.biblioteca.app.entidades.EventoAuditoria;

public interface EventoAuditoriaRepository extends MongoRepository<EventoAuditoria, String> {
    List<EventoAuditoria> findAllByOrderByFechaHoraDesc();
}
