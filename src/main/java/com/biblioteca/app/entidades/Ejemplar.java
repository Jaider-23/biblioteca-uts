package com.biblioteca.app.entidades;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.index.Indexed;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

@Document(collection = "ejemplares")
public class Ejemplar {
    @Id private String id;
    @NotBlank(message = "El código es obligatorio")
    @Size(max = 40, message = "El código no puede superar 40 caracteres")
    @Indexed(unique = true) private String codigo;
    @NotBlank(message = "Debe seleccionar una ficha bibliográfica") private String libroId;
    @NotBlank(message = "La ubicación es obligatoria")
    @Size(max = 120, message = "La ubicación no puede superar 120 caracteres")
    private String ubicacion;
    @NotNull(message = "Debe seleccionar un estado") private EstadoEjemplar estado = EstadoEjemplar.DISPONIBLE;

    public Ejemplar() {}
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getCodigo() { return codigo; }
    public void setCodigo(String codigo) { this.codigo = codigo; }
    public String getLibroId() { return libroId; }
    public void setLibroId(String libroId) { this.libroId = libroId; }
    public String getUbicacion() { return ubicacion; }
    public void setUbicacion(String ubicacion) { this.ubicacion = ubicacion; }
    public EstadoEjemplar getEstado() { return estado; }
    public void setEstado(EstadoEjemplar estado) { this.estado = estado; }
}
