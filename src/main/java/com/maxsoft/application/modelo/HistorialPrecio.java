package com.maxsoft.application.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.time.LocalDateTime;

/**
 * Un cambio del precio de venta de una presentación. Sin precio anterior es
 * una presentación nueva.
 */
@Entity
@Table(name = "historial_precio")
public class HistorialPrecio {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articulo_empaque", referencedColumnName = "codigo")
    private ArticuloEmpaque articuloEmpaque;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "articulo", referencedColumnName = "codigo")
    private Articulo articulo;

    @Column(name = "precio_anterior")
    private BigDecimal precioAnterior;

    @Column(name = "precio_nuevo")
    private BigDecimal precioNuevo;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "usuario")
    private String usuario;

    public HistorialPrecio() {
    }

    public HistorialPrecio(ArticuloEmpaque articuloEmpaque, Articulo articulo, BigDecimal precioAnterior,
            BigDecimal precioNuevo, LocalDateTime fecha, String usuario) {
        this.articuloEmpaque = articuloEmpaque;
        this.articulo = articulo;
        this.precioAnterior = precioAnterior;
        this.precioNuevo = precioNuevo;
        this.fecha = fecha;
        this.usuario = usuario;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public ArticuloEmpaque getArticuloEmpaque() {
        return articuloEmpaque;
    }

    public Articulo getArticulo() {
        return articulo;
    }

    public BigDecimal getPrecioAnterior() {
        return precioAnterior;
    }

    public BigDecimal getPrecioNuevo() {
        return precioNuevo;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public String getUsuario() {
        return usuario;
    }
}
