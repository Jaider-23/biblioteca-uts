package com.biblioteca.app.entidades;

import java.math.BigDecimal;
import java.time.LocalDate;
import org.springframework.data.annotation.Id;
import org.springframework.data.mongodb.core.mapping.Document;

@Document(collection = "multas")
public class Multa {
    @Id private String id;
    private String prestamoId;
    private String usuarioId;
    private BigDecimal valor;
    private String motivo;
    private EstadoMulta estado;
    private LocalDate fechaRegistro = LocalDate.now();
    private LocalDate fechaPago;
    private String registradoPagoPor;

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getPrestamoId() { return prestamoId; }
    public void setPrestamoId(String prestamoId) { this.prestamoId = prestamoId; }
    public String getUsuarioId() { return usuarioId; }
    public void setUsuarioId(String usuarioId) { this.usuarioId = usuarioId; }
    public BigDecimal getValor() { return valor; }
    public void setValor(BigDecimal valor) { this.valor = valor; }
    public String getMotivo() { return motivo; }
    public void setMotivo(String motivo) { this.motivo = motivo; }
    public EstadoMulta getEstado() { return estado; }
    public void setEstado(EstadoMulta estado) { this.estado = estado; }
    public LocalDate getFechaRegistro() { return fechaRegistro; }
    public void setFechaRegistro(LocalDate fechaRegistro) { this.fechaRegistro = fechaRegistro; }
    public LocalDate getFechaPago() { return fechaPago; }
    public void setFechaPago(LocalDate fechaPago) { this.fechaPago = fechaPago; }
    public String getRegistradoPagoPor() { return registradoPagoPor; }
    public void setRegistradoPagoPor(String registradoPagoPor) { this.registradoPagoPor = registradoPagoPor; }
}
