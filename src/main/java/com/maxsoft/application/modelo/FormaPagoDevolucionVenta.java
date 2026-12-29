package com.maxsoft.application.modelo;

import com.maxsoft.application.enums.FormaPago;
import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Date;

/**
 * Cómo se le reembolsó al cliente en una devolución de venta (efectivo,
 * tarjeta o transferencia) y cuánto. Una devolución combinada tiene varias filas.
 */
@Entity
@Table(name = "forma_pago_devolucion_venta")
public class FormaPagoDevolucionVenta implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "codigo")
    private Integer codigo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "factura", referencedColumnName = "codigo")
    private FacturaDeVenta factura;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma", nullable = false, length = 20)
    private FormaPago forma;

    @Column(name = "monto", nullable = false)
    private BigDecimal monto;

    @Column(name = "referencia", length = 60)
    private String referencia;

    @Column(name = "usuario", length = 100)
    private String usuario;

    @Column(name = "fecha_creacion", nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;

    /** Devolución a la que pertenece (devolucion_venta.codigo); null en las anteriores a la consulta. */
    @Column(name = "devolucion")
    private Integer devolucion;

    public Integer getDevolucion() {
        return devolucion;
    }

    public void setDevolucion(Integer devolucion) {
        this.devolucion = devolucion;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public FacturaDeVenta getFactura() {
        return factura;
    }

    public void setFactura(FacturaDeVenta factura) {
        this.factura = factura;
    }

    public FormaPago getForma() {
        return forma;
    }

    public void setForma(FormaPago forma) {
        this.forma = forma;
    }

    public BigDecimal getMonto() {
        return monto;
    }

    public void setMonto(BigDecimal monto) {
        this.monto = monto;
    }

    public String getReferencia() {
        return referencia;
    }

    public void setReferencia(String referencia) {
        this.referencia = referencia;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
