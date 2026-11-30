package com.biblioteca.app.entidades;

import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "eventos_auditoria")
public class EventoAuditoria {
    @Id private String id;
    private String usuario;
    private String rol;
    private LocalDateTime fechaHora = LocalDateTime.now();
    private String accion;
    private String entidad;
    private String entidadId;
    private String detalle;

    public String getId(){return id;} public void setId(String v){id=v;}
    public String getUsuario(){return usuario;} public void setUsuario(String v){usuario=v;}
    public String getRol(){return rol;} public void setRol(String v){rol=v;}
    public LocalDateTime getFechaHora(){return fechaHora;} public void setFechaHora(LocalDateTime v){fechaHora=v;}
    public String getAccion(){return accion;} public void setAccion(String v){accion=v;}
    public String getEntidad(){return entidad;} public void setEntidad(String v){entidad=v;}
    public String getEntidadId(){return entidadId;} public void setEntidadId(String v){entidadId=v;}
    public String getDetalle(){return detalle;} public void setDetalle(String v){detalle=v;}
}
