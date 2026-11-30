package com.biblioteca.app.entidades;

import java.util.ArrayList;
import java.util.List;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;

@Document(collection = "recursos_digitales")
public class RecursoDigital {
    @Id private String id;
    @NotBlank private String titulo;
    @NotBlank private String tipo;
    private String autor;
    private String descripcion;
    @NotBlank private String ubicacion;
    private boolean restringido;
    private List<String> rolesPermitidos = new ArrayList<>();
    private boolean activo = true;

    public String getId(){return id;} public void setId(String v){id=v;}
    public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
    public String getTipo(){return tipo;} public void setTipo(String v){tipo=v;}
    public String getAutor(){return autor;} public void setAutor(String v){autor=v;}
    public String getDescripcion(){return descripcion;} public void setDescripcion(String v){descripcion=v;}
    public String getUbicacion(){return ubicacion;} public void setUbicacion(String v){ubicacion=v;}
    public boolean isRestringido(){return restringido;} public void setRestringido(boolean v){restringido=v;}
    public List<String> getRolesPermitidos(){return rolesPermitidos;} public void setRolesPermitidos(List<String> v){rolesPermitidos=v == null ? new ArrayList<>() : v;}
    public boolean isActivo(){return activo;} public void setActivo(boolean v){activo=v;}
}
