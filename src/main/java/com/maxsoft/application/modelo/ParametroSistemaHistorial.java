package com.maxsoft.application.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/** Un cambio de un parámetro de la configuración: quién, cuándo, de qué valor a cuál. */
@Entity
@Table(name = "parametro_sistema_historial")
public class ParametroSistemaHistorial {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Long codigo;

    @Column(name = "clave", nullable = false, length = 60)
    private String clave;

    @Column(name = "valor_anterior", length = 500)
    private String valorAnterior;

    @Column(name = "valor_nuevo", length = 500)
    private String valorNuevo;

    @Column(name = "usuario", length = 60)
    private String usuario;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    public ParametroSistemaHistorial() {
    }

    public ParametroSistemaHistorial(String clave, String valorAnterior, String valorNuevo, String usuario,
            LocalDateTime fecha) {
        this.clave = clave;
        this.valorAnterior = valorAnterior;
        this.valorNuevo = valorNuevo;
        this.usuario = usuario;
        this.fecha = fecha;
    }

    public Long getCodigo() {
        return codigo;
    }

    public String getClave() {
        return clave;
    }

    public String getValorAnterior() {
        return valorAnterior;
    }

    public String getValorNuevo() {
        return valorNuevo;
    }

    public String getUsuario() {
        return usuario;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }
}
