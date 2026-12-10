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
 * Una forma de pago de un abono de CxC (efectivo, tarjeta, transferencia o
 * cheque) con su monto. Un pago combinado tiene varias filas; la suma es el
 * total del recibo.
 */
@Entity
@Table(name = "forma_pago_recibo_ingreso")
public class FormaPagoReciboIngreso implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "codigo")
    private Integer codigo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "recibo", referencedColumnName = "codigo")
    private ReciboDeIngreso recibo;

    @Enumerated(EnumType.STRING)
    @Column(name = "forma", nullable = false, length = 20)
    private FormaPago forma;

    @Column(name = "monto", nullable = false)
    private BigDecimal monto;

    /** Cheque: número. Transferencia: referencia. Tarjeta: aprobación (opcional). */
    @Column(name = "referencia", length = 60)
    private String referencia;

    @Column(name = "fecha_creacion", nullable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;

    public FormaPagoReciboIngreso() {
    }

    public Integer getCodigo() {
        return codigo;
    }

    public ReciboDeIngreso getRecibo() {
        return recibo;
    }

    public void setRecibo(ReciboDeIngreso recibo) {
        this.recibo = recibo;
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

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }
}
