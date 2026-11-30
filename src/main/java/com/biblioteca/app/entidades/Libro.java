package com.biblioteca.app.entidades;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
@Document(collection="libros")
public class Libro {
 @Id private String id;
 @NotBlank(message="El título es obligatorio") @Size(max=180) private String titulo;
 @NotBlank(message="El autor es obligatorio") @Size(max=150) private String autor;
 private String isbn;
 @NotBlank(message="La categoría es obligatoria") private String categoria;
 private String editorial;
 private Integer anioPublicacion;
 private String descripcion;
 private boolean activo=true;
 public Libro(){}
 public String getId(){return id;} public void setId(String v){id=v;}
 public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
 public String getAutor(){return autor;} public void setAutor(String v){autor=v;}
 public String getIsbn(){return isbn;} public void setIsbn(String v){isbn=v;}
 public String getCategoria(){return categoria;} public void setCategoria(String v){categoria=v;}
 public String getEditorial(){return editorial;} public void setEditorial(String v){editorial=v;}
 public Integer getAnioPublicacion(){return anioPublicacion;} public void setAnioPublicacion(Integer v){anioPublicacion=v;}
 public String getDescripcion(){return descripcion;} public void setDescripcion(String v){descripcion=v;}
 public boolean isActivo(){return activo;} public void setActivo(boolean v){activo=v;}
}