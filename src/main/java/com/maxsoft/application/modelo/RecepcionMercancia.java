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
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.math.BigDecimal;
import java.util.Collection;
import java.util.Date;

/**
 *
 * @author Maximiliano
 */
@Entity
@Table(name = "recepcion_mercancia")
@NamedQueries({
    @NamedQuery(name = "RecepcionMercancia.findAll", query = "SELECT r FROM RecepcionMercancia r")})
public class RecepcionMercancia implements Serializable {

    @Basic(optional = false)
    @NotNull
    @Column(name = "fecha")
//    @Temporal(TemporalTypeTemporalType.TIMESTAMP)
    private Date fecha;
    @Basic(optional = false)
    @NotNull()
    @Size(min = 1, max = 50)
    @Column(name = "numero_documento")
    private String numeroDocumento;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 50)
//    @Column(Tempora"nombre_documento")
    @Column(name = "nombre_documento")
    private String nombreDocumento;
    @Size(max = 150)
    @Column(name = "nombre_proveedor")
    private String nombreProveedor;
    @Basic(optional = false)
    @NotNull
    @Lob()
    @Size(min = 1, max = 65535)
    @Column(name = "comentario")
    private String comentario;
    @Basic(optional = false)
    @NotNull()
    @Column(name = "subtotal")
    private BigDecimal subtotal;
    @Basic(optional = false)
    @NotNull
    @Column(name = "total_itbis")
    private BigDecimal totalItbis;
    // @Max(value=?)  @Min(value=?)//if you know range of your decimal fields consider using these annotations to enforce field validation
    @Basic(optional = false)
    @NotNull
    @Column(name = "total")
    private BigDecimal total;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 20)
    @Column(name = "nombre_estado")
    private String nombreEstado;
    @Basic(optional = false)
    @NotNull
    @Size(min = 1, max = 120)
    @Column(name = "nombre_usuario")
    private String nombreUsuario;
    @Size(max = 20)
    @Column(name = "numero_oc")
    private String numeroOc;
    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "codigo")
    private Integer codigo;
    @OneToMany(mappedBy = "recepcionMercancia")
    private Collection<FacturaDeCompra> facturaDeCompraCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "recepcionMercancia")
    private Collection<DetalleRecepcionMercancia> detalleRecepcionMercanciaCollection;

    /** Vacíos que se lleva el camión del proveedor (código del envase → cantidad); no se guarda aquí. */
    @jakarta.persistence.Transient
    private java.util.Map<Integer, Integer> vaciosEntregados = new java.util.LinkedHashMap<>();

    public java.util.Map<Integer, Integer> getVaciosEntregados() {
        return vaciosEntregados;
    }
    @JoinColumn(name = "almacen", referencedColumnName = "codigo")
    @ManyToOne
    private Almacen almacen;
    @JoinColumn(name = "estado_documento", referencedColumnName = "codigo")
    @ManyToOne(optional = false)
    private EstadoDocumento estadoDocumento;
    @JoinColumn(name = "orden_compra", referencedColumnName = "codigo")
    @ManyToOne
    private OrdenDeCompra ordenCompra;
    @JoinColumn(name = "proveedor", referencedColumnName = "codigo")
    @ManyToOne(optional = false)
    private Proveedor proveedor;
    @JoinColumn(name = "tipo_documento", referencedColumnName = "codigo")
    @ManyToOne(optional = false)
    private TipoDocumento tipoDocumento;
    @JoinColumn(name = "usuario", referencedColumnName = "codigo")
    @ManyToOne(optional = false)
    private Usuario usuario;
    @JoinColumn(name = "condicion_pago", referencedColumnName = "codigo")
    @ManyToOne
    private CondicionPago condicionPago;

    public RecepcionMercancia() {
    }

    public RecepcionMercancia(Integer codigo) {
        this.codigo = codigo;
    }

    public RecepcionMercancia(Integer codigo, Date fecha, String numeroDocumento, String nombreDocumento, String comentario, BigDecimal subtotal, BigDecimal totalItbis, BigDecimal total, String nombreEstado, String nombreUsuario) {
        this.codigo = codigo;
        this.fecha = fecha;
        this.numeroDocumento = numeroDocumento;
        this.nombreDocumento = nombreDocumento;
        this.comentario = comentario;
        this.subtotal = subtotal;
        this.totalItbis = totalItbis;
        this.total = total;
        this.nombreEstado = nombreEstado;
        this.nombreUsuario = nombreUsuario;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public void setCodigo(Integer codigo) {
        this.codigo = codigo;
    }

    public String getNumeroDocumento() {
        return numeroDocumento;
    }

    public void setNumeroDocumento(String numeroDocumento) {
        this.numeroDocumento = numeroDocumento;
    }

    public String getNombreDocumento() {
        return nombreDocumento;
    }

    public void setNombreDocumento(String nombreDocumento) {
        this.nombreDocumento = nombreDocumento;
    }

    public String getNombreProveedor() {
        return nombreProveedor;
    }

    public void setNombreProveedor(String nombreProveedor) {
        this.nombreProveedor = nombreProveedor;
    }

    public BigDecimal getTotalItbis() {
        return totalItbis;
    }

    public void setTotalItbis(BigDecimal totalItbis) {
        this.totalItbis = totalItbis;
    }

    public String getNombreEstado() {
        return nombreEstado;
    }

    public void setNombreEstado(String nombreEstado) {
        this.nombreEstado = nombreEstado;
    }

    public String getNombreUsuario() {
        return nombreUsuario;
    }

    public void setNombreUsuario(String nombreUsuario) {
        this.nombreUsuario = nombreUsuario;
    }

    public String getNumeroOc() {
        return numeroOc;
    }

    public void setNumeroOc(String numeroOc) {
        this.numeroOc = numeroOc;
    }

    public Collection<FacturaDeCompra> getFacturaDeCompraCollection() {
        return facturaDeCompraCollection;
    }

    public void setFacturaDeCompraCollection(Collection<FacturaDeCompra> facturaDeCompraCollection) {
        this.facturaDeCompraCollection = facturaDeCompraCollection;
    }

    public Collection<DetalleRecepcionMercancia> getDetalleRecepcionMercanciaCollection() {
        return detalleRecepcionMercanciaCollection;
    }

    public void setDetalleRecepcionMercanciaCollection(Collection<DetalleRecepcionMercancia> detalleRecepcionMercanciaCollection) {
        this.detalleRecepcionMercanciaCollection = detalleRecepcionMercanciaCollection;
    }

    public Almacen getAlmacen() {
        return almacen;
    }

    public void setAlmacen(Almacen almacen) {
        this.almacen = almacen;
    }

    public EstadoDocumento getEstadoDocumento() {
        return estadoDocumento;
    }

    public void setEstadoDocumento(EstadoDocumento estadoDocumento) {
        this.estadoDocumento = estadoDocumento;
    }

    public OrdenDeCompra getOrdenCompra() {
        return ordenCompra;
    }

    public void setOrdenCompra(OrdenDeCompra ordenCompra) {
        this.ordenCompra = ordenCompra;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    public void setTipoDocumento(TipoDocumento tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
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
        if (!(object instanceof RecepcionMercancia)) {
            return false;
        }
        RecepcionMercancia other = (RecepcionMercancia) object;
        if ((this.codigo == null && other.codigo != null) || (this.codigo != null && !this.codigo.equals(other.codigo))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return "com.maxsoft.application.modelo.RecepcionMercancia[ codigo=" + codigo + " ]";
    }

    public Date getFecha() {
        return fecha;
    }

    public void setFecha(Date fecha) {
        this.fecha = fecha;
    }

    public String getComentario() {
        return comentario;
    }

    public void setComentario(String comentario) {
        this.comentario = comentario;
    }

    public BigDecimal getSubtotal() {
        return subtotal;
    }

    public void setSubtotal(BigDecimal subtotal) {
        this.subtotal = subtotal;
    }

    public BigDecimal getTotal() {
        return total;
    }

    public void setTotal(BigDecimal total) {
        this.total = total;
    }

    
    /**
     * @return the condicionPago
     */
    public CondicionPago getCondicionPago() {
        return condicionPago;
    }

    /**
     * @param condicionPago the condicionPago to set
     */
    public void setCondicionPago(CondicionPago condicionPago) {
        this.condicionPago = condicionPago;
    }
    
    
}
