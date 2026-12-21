package com.maxsoft.application.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Valor de un parámetro de la configuración general que el administrador
 * cambió. La clave es el nombre del enum {@link com.maxsoft.application.enums.Parametro}.
 */
@Entity
@Table(name = "parametro_sistema")
public class ParametroSistema {

    @Id
    @Column(name = "clave", length = 60)
    private String clave;

    @Column(name = "valor", length = 500)
    private String valor;

    @Column(name = "actualizado_por", length = 60)
    private String actualizadoPor;

    @Column(name = "fecha_actualizacion")
    private LocalDateTime fechaActualizacion;

    public ParametroSistema() {
    }

    public ParametroSistema(String clave) {
        this.clave = clave;
    }

    public String getClave() {
        return clave;
    }

    public void setClave(String clave) {
        this.clave = clave;
    }

    public String getValor() {
        return valor;
    }

    public void setValor(String valor) {
        this.valor = valor;
    }

    public String getActualizadoPor() {
        return actualizadoPor;
    }

    public void setActualizadoPor(String actualizadoPor) {
        this.actualizadoPor = actualizadoPor;
    }

    public LocalDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(LocalDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
