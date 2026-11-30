package com.biblioteca.app.entidades;

import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;
import jakarta.validation.constraints.NotBlank;

@Document(collection = "documentos_archivo")
public class DocumentoArchivo {
    @Id private String id;
    @NotBlank private String identificador;
    @NotBlank private String titulo;
    @NotBlank private String serie;
    private String metadatos;
    @NotBlank private String ubicacion;
    private String nivelAcceso = "RESTRINGIDO";
    private boolean activo = true;

    public String getId(){return id;} public void setId(String v){id=v;}
    public String getIdentificador(){return identificador;} public void setIdentificador(String v){identificador=v;}
    public String getTitulo(){return titulo;} public void setTitulo(String v){titulo=v;}
    public String getSerie(){return serie;} public void setSerie(String v){serie=v;}
    public String getMetadatos(){return metadatos;} public void setMetadatos(String v){metadatos=v;}
    public String getUbicacion(){return ubicacion;} public void setUbicacion(String v){ubicacion=v;}
    public String getNivelAcceso(){return nivelAcceso;} public void setNivelAcceso(String v){nivelAcceso=v;}
    public boolean isActivo(){return activo;} public void setActivo(boolean v){activo=v;}
}
