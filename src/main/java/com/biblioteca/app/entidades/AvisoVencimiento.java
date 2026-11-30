package com.biblioteca.app.entidades;

import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "avisos_vencimiento")
public class AvisoVencimiento {
    @Id private String id;
    private String prestamoId;
    private String usuarioId;
    private String tipo;
    private LocalDate fechaVencimiento;
    private LocalDateTime fechaGeneracion = LocalDateTime.now();
    private String mensaje;
    private boolean leido;

    public String getId(){return id;} public void setId(String v){id=v;}
    public String getPrestamoId(){return prestamoId;} public void setPrestamoId(String v){prestamoId=v;}
    public String getUsuarioId(){return usuarioId;} public void setUsuarioId(String v){usuarioId=v;}
    public String getTipo(){return tipo;} public void setTipo(String v){tipo=v;}
    public LocalDate getFechaVencimiento(){return fechaVencimiento;} public void setFechaVencimiento(LocalDate v){fechaVencimiento=v;}
    public LocalDateTime getFechaGeneracion(){return fechaGeneracion;} public void setFechaGeneracion(LocalDateTime v){fechaGeneracion=v;}
    public String getMensaje(){return mensaje;} public void setMensaje(String v){mensaje=v;}
    public boolean isLeido(){return leido;} public void setLeido(boolean v){leido=v;}
}
