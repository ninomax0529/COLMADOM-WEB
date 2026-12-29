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
import java.io.Serializable;
import java.math.BigDecimal;

/** Un artículo devuelto en una devolución de venta, al precio que se cobró. */
@Entity
@Table(name = "detalle_devolucion_venta")
public class DetalleDevolucionVenta implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "devolucion", referencedColumnName = "codigo")
    private DevolucionVenta devolucion;

    /** Línea de la factura de la que salió (detalle_factura_de_venta.codigo). */
    @Column(name = "detalle_factura")
    private Integer detalleFactura;

    @Column(name = "descripcion", nullable = false, length = 255)
    private String descripcion;

    @Column(name = "cantidad", nullable = false)
    private BigDecimal cantidad;

    @Column(name = "monto", nullable = false)
    private BigDecimal monto;

    public Integer getCodigo() {
        return codigo;
    }

    public DevolucionVenta getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(DevolucionVenta devolucion) {
        this.devolucion = devolucion;
    }

    public Integer getDetalleFactura() {
        return detalleFactura;
    }

    public void setDetalleFactura(Integer detalleFactura) {
        this.detalleFactura = detalleFactura;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public BigDecimal getCantidad() {
        return cantidad;
    }

    public void setCantidad(BigDecimal cantidad) {
        this.cantidad = cantidad;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }
}
