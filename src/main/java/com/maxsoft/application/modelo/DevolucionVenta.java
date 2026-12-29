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
import java.time.LocalDateTime;

/**
 * Una devolución de venta hecha desde el POS: qué factura, cuánto se devolvió
 * y cómo se liquidó (rebaja de lo pendiente y reembolso al cliente). Las líneas
 * están en {@link DetalleDevolucionVenta}; el reembolso por forma, en
 * {@link FormaPagoDevolucionVenta}.
 */
@Entity
@Table(name = "devolucion_venta")
public class DevolucionVenta implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @ManyToOne(optional = false, fetch = FetchType.LAZY)
    @JoinColumn(name = "factura", referencedColumnName = "codigo")
    private FacturaDeVenta factura;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Column(name = "usuario", length = 100)
    private String usuario;

    @Column(name = "motivo")
    private String motivo;

    /** Todo lo devuelto: mercancía + depósito de envases. */
    @Column(name = "total", nullable = false)
    private BigDecimal total = BigDecimal.ZERO;

    /** Depósito de envases incluido en el total (solo en devolución total). */
    @Column(name = "deposito", nullable = false)
    private BigDecimal deposito = BigDecimal.ZERO;

    /** Parte del total que rebajó lo que la factura debía. */
    @Column(name = "a_pendiente", nullable = false)
    private BigDecimal aPendiente = BigDecimal.ZERO;

    /** Lo entregado al cliente (efectivo, datáfono, transferencia). */
    @Column(name = "reembolso", nullable = false)
    private BigDecimal reembolso = BigDecimal.ZERO;

    @Column(name = "devolucion_total", nullable = false)
    private boolean devolucionTotal;

    /** Turno de caja del que salió el reembolso; null si no hubo reembolso. */
    @Column(name = "caja_turno")
    private Long cajaTurno;

    @Column(name = "entrada_inventario")
    private Integer entradaInventario;

    public Integer getCodigo() {
        return codigo;
    }

    public FacturaDeVenta getFactura() {
        return factura;
    }

    public void setFactura(FacturaDeVenta factura) {
        this.factura = factura;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public void setFecha(LocalDateTime fecha) {
        this.fecha = fecha;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getDeposito() {
        return deposito;
    }

    public void setDeposito(BigDecimal deposito) {
        this.deposito = deposito;
    }

    public BigDecimal getAPendiente() {
        return aPendiente;
    }

    public void setAPendiente(BigDecimal aPendiente) {
        this.aPendiente = aPendiente;
    }

    public BigDecimal getReembolso() {
        return reembolso;
    }

    public void setReembolso(BigDecimal reembolso) {
        this.reembolso = reembolso;
    }

    public boolean isDevolucionTotal() {
        return devolucionTotal;
    }

    public void setDevolucionTotal(boolean devolucionTotal) {
        this.devolucionTotal = devolucionTotal;
    }

    public Long getCajaTurno() {
        return cajaTurno;
    }

    public void setCajaTurno(Long cajaTurno) {
        this.cajaTurno = cajaTurno;
    }

    public Integer getEntradaInventario() {
        return entradaInventario;
    }

    public void setEntradaInventario(Integer entradaInventario) {
        this.entradaInventario = entradaInventario;
    }

    /** Nombre del cliente de la factura (el escrito en la venta o el del cliente). */
    public String getNombreCliente() {
        if (factura == null) {
            return null;
        }
        if (factura.getNombreCliente() != null && !factura.getNombreCliente().isBlank()) {
            return factura.getNombreCliente();
        }
        return factura.getCliente() != null ? factura.getCliente().getNombre() : null;
    }
}
