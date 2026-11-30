package com.biblioteca.app.entidades;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
@Document(collection="prestamos")
public class Prestamo {
 @Id private String id;
 private String usuarioId;
 private String ejemplarId;
 private LocalDate fechaPrestamo;
 private LocalDate fechaVencimiento;
 private LocalDate fechaDevolucion;
 private EstadoPrestamo estado=EstadoPrestamo.ACTIVO;
 private String registradoPor;
 private int renovaciones;
 private List<String> historialRenovaciones = new ArrayList<>();
 public Prestamo(){}
 public String getId(){return id;} public void setId(String v){id=v;}
 public String getUsuarioId(){return usuarioId;} public void setUsuarioId(String v){usuarioId=v;}
 public String getEjemplarId(){return ejemplarId;} public void setEjemplarId(String v){ejemplarId=v;}
 public LocalDate getFechaPrestamo(){return fechaPrestamo;} public void setFechaPrestamo(LocalDate v){fechaPrestamo=v;}
 public LocalDate getFechaVencimiento(){return fechaVencimiento;} public void setFechaVencimiento(LocalDate v){fechaVencimiento=v;}
 public LocalDate getFechaDevolucion(){return fechaDevolucion;} public void setFechaDevolucion(LocalDate v){fechaDevolucion=v;}
 public EstadoPrestamo getEstado(){return estado;} public void setEstado(EstadoPrestamo v){estado=v;}
 public String getRegistradoPor(){return registradoPor;} public void setRegistradoPor(String v){registradoPor=v;}
 public int getRenovaciones(){return renovaciones;} public void setRenovaciones(int v){renovaciones=v;}
 public List<String> getHistorialRenovaciones(){return historialRenovaciones;} public void setHistorialRenovaciones(List<String> v){historialRenovaciones=v==null?new ArrayList<>():v;}
}
