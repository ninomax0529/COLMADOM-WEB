/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.modelo;

import jakarta.persistence.Basic;
import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Lob;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.OneToOne;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.Date;

/**
 *
 * @author Maximiliano
 */
@Entity
@Table(name = "factura_de_venta")
@NamedQueries({
    @NamedQuery(name = "FacturaDeVenta.findAll", query = "SELECT f FROM FacturaDeVenta f")})
public class FacturaDeVenta implements Serializable {

    @Size(max = 25)
    @Column(name = "ncf")
    private String ncf;
    @Size(max = 200)
    @Column(name = "nombre_cliente")
    private String nombreCliente;
    @Size(max = 60)
    @Column(name = "nombre_delivery")
    private String nombreDelivery;
    @Lob()
    @Size(max = 5535)
    @Column(name = "comentario")
    private String comentario;
    @Size(max = 80)
    @Column(name = "nombre_usuario")
    private String nombreUsuario;

    /** Turno de caja donde se cobró (de ahí sale la caja que imprime el ticket). */
    @Column(name = "caja_turno")
    private Long cajaTurno;

    public Long getCajaTurno() {
        return cajaTurno;
    }

    public void setCajaTurno(Long cajaTurno) {
        this.cajaTurno = cajaTurno;
    }

    @Size(max = 80)
    @Column(name = "anulada_por")
    private String anuladaPor;
    @Size(max = 150)
    @Column(name = "direccion")
    private String direccion;
    /** Seguimiento del delivery: null/EN_RUTA, ENTREGADO o DEVUELTO (ver EstadoEntrega). */
    @Column(name = "estado_entrega", length = 12)
    private String estadoEntrega;
    /** Hora en que salió (null = fechaCreacion); cambia al reenviar. */
    @Column(name = "fecha_salida")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaSalida;
    @Column(name = "fecha_entrega")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaEntrega;
    /** Con cuánto dijo el cliente que paga (devuelta que lleva el motorista). */
    @Column(name = "paga_con", precision = 12, scale = 2)
    private java.math.BigDecimal pagaCon;
    @Column(name = "observacion_entrega", length = 200)
    private String observacionEntrega;
    @Column(name = "usuario_entrega", length = 60)
    private String usuarioEntrega;
    @Column(name = "fecha_actualizacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaActualizacion;
    // (La relación con DetalleLiquidacionDelivery se quitó: una factura puede
    // tener varias líneas si se anula una liquidación y se vuelve a liquidar.)
    @OneToMany(mappedBy = "factura")
    private Collection<DetalleReciboDeIngreso> detalleReciboDeIngresoCollection;

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "codigo")
    private Integer codigo;
    @Column(name = "numero_documento")
    private Integer numeroDocumento;
    @Column(name = "tipo_documento")
    private Integer tipoDocumento;
    @Column(name = "secuencia_documento")
    private Integer secuenciaDocumento;
    @Column(name = "tipo_ncf")
    private Integer tipoNcf;
    @Column(name = "fecha")
    @Temporal(TemporalType.DATE)
    private Date fecha;
    @Column(name = "fecha_creacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;
    @Column(name = "anulada")
    private Boolean anulada;
    @Column(name = "fecha_anulada")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaAnulada;
    @Column(name = "usuario")
    private Integer usuario;
    // @Max(value=?)  @Min(value=?)//if you know range of your decimal fields consider using these annotations to enforce field validation
    @Column(name = "sub_total")
    private BigDecimal subTotal;
    @Column(name = "total_descuento")
    private BigDecimal totalDescuento;
    @Column(name = "porciento_descuento")
    private BigDecimal porcientoDescuento;
    @Column(name = "total_itbis")
    private BigDecimal totalItbis;
    @Column(name = "porciento_itbis")
    private BigDecimal porcientoItbis;
    @Column(name = "total")
    private BigDecimal total;
    @Column(name = "total_pagado")
    private BigDecimal totalPagado;
    @Column(name = "total_pendiente")
    private BigDecimal totalPendiente;
    /** Monto acumulado de devoluciones (a precio de venta). Pendiente = total - devuelto - pagado. */
    @Column(name = "total_devuelto")
    private BigDecimal totalDevuelto = BigDecimal.ZERO;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "factura")
    private Collection<DetalleFacturaDeVenta> detalleFacturaDeVentaCollection;
    @JoinColumn(name = "cliente", referencedColumnName = "codigo")
    @ManyToOne
    private Cliente cliente;
    @JoinColumn(name = "delivery", referencedColumnName = "codigo")
    @ManyToOne
    private Delivery delivery;
    @JoinColumn(name = "estado_factura", referencedColumnName = "codigo")
    @ManyToOne
    private EstadoFactura estadoFactura;
    @JoinColumn(name = "tipo_venta", referencedColumnName = "codigo")
    @ManyToOne
    private TipoVenta tipoVenta;

    public FacturaDeVenta() {
    }

    public FacturaDeVenta(Integer codigo) {
        this.codigo = codigo;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public void setCodigo(Integer codigo) {
        this.codigo = codigo;
    }

    public Integer getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(Integer numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public Integer getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(Integer tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public Integer getSecuenciaDocumento() {
        return secuenciaDocumento;
    }

    public void setSecuenciaDocumento(Integer secuenciaDocumento) {
        this.secuenciaDocumento = secuenciaDocumento;
    }

    public Integer getTipoNcf() {
        return tipoNcf;
    }

    public void setTipoNcf(Integer tipoNcf) {
        this.tipoNcf = tipoNcf;
    }


    public String getNombreCliente() {
        return nombreCliente;
    }

    public void setNombreCliente(String nombreCliente) {
        this.nombreCliente = nombreCliente;
    }

    public String getNombreDelivery() {
        return nombreDelivery;
    }

    public void setNombreDelivery(String nombreDelivery) {
        this.nombreDelivery = nombreDelivery;
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Boolean getAnulada() {
        return anulada;
    }

    public void setAnulada(Boolean anulada) {
        this.anulada = anulada;
    }

    public Date getFechaAnulada() {
        return fechaAnulada;
    }

    public void setFechaAnulada(Date fechaAnulada) {
        this.fechaAnulada = fechaAnulada;
    }

    public Integer getUsuario() {
        return usuario;
    }

    public void setUsuario(Integer usuario) {
        this.usuario = usuario;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getAnuladaPor() {
        return anuladaPor;
    }

    public void setAnuladaPor(String anuladaPor) {
        this.anuladaPor = anuladaPor;
    }

    public BigDecimal getSubTotal() {
        return subTotal;
    }

    public void setSubTotal(BigDecimal subTotal) {
        this.subTotal = subTotal;
    }

    public BigDecimal getTotalDescuento() {
        return totalDescuento;
    }

    public void setTotalDescuento(BigDecimal totalDescuento) {
        this.totalDescuento = totalDescuento;
    }

    public BigDecimal getPorcientoDescuento() {
        return porcientoDescuento;
    }

    public void setPorcientoDescuento(BigDecimal porcientoDescuento) {
        this.porcientoDescuento = porcientoDescuento;
    }

    public BigDecimal getTotalItbis() {
        return totalItbis;
    }

    public void setTotalItbis(BigDecimal totalItbis) {
        this.totalItbis = totalItbis;
    }

    public BigDecimal getPorcientoItbis() {
        return porcientoItbis;
    }

    public void setPorcientoItbis(BigDecimal porcientoItbis) {
        this.porcientoItbis = porcientoItbis;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    public BigDecimal getTotalPagado() {
        return totalPagado;
    }

    public void setTotalPagado(BigDecimal totalPagado) {
        this.totalPagado = totalPagado;
    }

    public BigDecimal getTotalPendiente() {
        return totalPendiente;
    }

    public void setTotalPendiente(BigDecimal totalPendiente) {
        this.totalPendiente = totalPendiente;
    }

    public BigDecimal getTotalDevuelto() {
        return totalDevuelto != null ? totalDevuelto : BigDecimal.ZERO;
    }

    public void setTotalDevuelto(BigDecimal totalDevuelto) {
        this.totalDevuelto = totalDevuelto;
    }


    public Collection<DetalleFacturaDeVenta> getDetalleFacturaDeVentaCollection() {
        return detalleFacturaDeVentaCollection;
    }

    public void setDetalleFacturaDeVentaCollection(Collection<DetalleFacturaDeVenta> detalleFacturaDeVentaCollection) {
        this.detalleFacturaDeVentaCollection = detalleFacturaDeVentaCollection;
    }

    public Cliente getCliente() {
        return cliente;
    }

    public void setCliente(Cliente cliente) {
        this.cliente = cliente;
    }

    public Delivery getDelivery() {
        return delivery;
    }

    public void setDelivery(Delivery delivery) {
        this.delivery = delivery;
    }

    public EstadoFactura getEstadoFactura() {
        return estadoFactura;
    }

    public void setEstadoFactura(EstadoFactura estadoFactura) {
        this.estadoFactura = estadoFactura;
    }

    public TipoVenta getTipoVenta() {
        return tipoVenta;
    }

    public void setTipoVenta(TipoVenta tipoVenta) {
        this.tipoVenta = tipoVenta;
    }

    @Override
    public int hashCode() {
        int hash = 0;
        hash += (codigo != null ? codigo.hashCode() : 0);
        return hash;
    }

    @Override
    public boolean equals(Object object) {
        // TODO: Warning - this method won't work in the case the id fields are not set
        if (!(object instanceof FacturaDeVenta)) {
            return false;
        }
        FacturaDeVenta other = (FacturaDeVenta) object;
        if ((this.codigo == null && other.codigo != null) || (this.codigo != null && !this.codigo.equals(other.codigo))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return codigo.toString();
    }


    public Collection<DetalleReciboDeIngreso> getDetalleReciboDeIngresoCollection() {
        return detalleReciboDeIngresoCollection;
    }

    public void setDetalleReciboDeIngresoCollection(Collection<DetalleReciboDeIngreso> detalleReciboDeIngresoCollection) {
        this.detalleReciboDeIngresoCollection = detalleReciboDeIngresoCollection;
    }


    public Date getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(Date fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }


    public String getNcf() {
        return ncf;
    }

    public void setNcf(String ncf) {
        this.ncf = ncf;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    public String getDireccion() {
        return direccion;
    }

    public void setDireccion(String direccion) {
        this.direccion = direccion;
    }

    public String getEstadoEntrega() {
        return estadoEntrega;
    }

    public void setEstadoEntrega(String estadoEntrega) {
        this.estadoEntrega = estadoEntrega;
    }

    public Date getFechaSalida() {
        return fechaSalida;
    }

    public void setFechaSalida(Date fechaSalida) {
        this.fechaSalida = fechaSalida;
    }

    public Date getFechaEntrega() {
        return fechaEntrega;
    }

    public void setFechaEntrega(Date fechaEntrega) {
        this.fechaEntrega = fechaEntrega;
    }

    public java.math.BigDecimal getPagaCon() {
        return pagaCon;
    }

    public void setPagaCon(java.math.BigDecimal pagaCon) {
        this.pagaCon = pagaCon;
    }

    public String getObservacionEntrega() {
        return observacionEntrega;
    }

    public void setObservacionEntrega(String observacionEntrega) {
        this.observacionEntrega = observacionEntrega;
    }

    public String getUsuarioEntrega() {
        return usuarioEntrega;
    }

    public void setUsuarioEntrega(String usuarioEntrega) {
        this.usuarioEntrega = usuarioEntrega;
    }
    

    // ===== Lotes: dato de paso entre servicios (no se guarda) =====
    /** Supervisor que autorizÃ³ vender artÃ­culos de lotes vencidos en esta factura. */
    @jakarta.persistence.Transient
    private String autorizadoLoteVencidoPor;

    public String getAutorizadoLoteVencidoPor() {
        return autorizadoLoteVencidoPor;
    }

    public void setAutorizadoLoteVencidoPor(String autorizadoLoteVencidoPor) {
        this.autorizadoLoteVencidoPor = autorizadoLoteVencidoPor;
    }

    /** Se vendió de lotes vencidos sin clave (Configuración «con aviso»): una línea por artículo, para el cajero. */
    @jakarta.persistence.Transient
    private java.util.List<String> avisoLoteVencido;

    public java.util.List<String> getAvisoLoteVencido() {
        return avisoLoteVencido;
    }

    public void setAvisoLoteVencido(java.util.List<String> avisoLoteVencido) {
        this.avisoLoteVencido = avisoLoteVencido;
    }
}
