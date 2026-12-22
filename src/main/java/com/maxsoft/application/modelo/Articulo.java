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
@Table(name = "articulo")
@NamedQueries({
    @NamedQuery(name = "Articulo.findAll", query = "SELECT a FROM Articulo a")})
public class Articulo implements Serializable {

    @Basic(optional = false)
    @NotNull
    @Column(name = "numero")
    private int numero;
    @Lob
    @Size(max = 65535)
    @Column(name = "descripcion")
    private String descripcion;
    @Size(max = 80)
    @Column(name = "codigo_de_barra")
    private String codigoDeBarra;
    @Basic(optional = false)
    @NotNull
    @Column(name = "exento_itbis")
    private boolean exentoItbis;
    @Basic(optional = false)
    @NotNull
    @Column(name = "inventariable")
    private boolean inventariable;
    @Basic(optional = false)
    @NotNull
    @Column(name = "permitir_venta_sin_existencia")
    private boolean permitirVentaSinExistencia;
    @Size(max = 25)
    @Column(name = "modelo")
    private String modelo;
    @Size(max = 80)
    @Column(name = "marca")
    private String marca;
    @Size(max = 80)
    @Column(name = "nombre_linea")
    private String nombreLinea;
    @Basic(optional = false)
    @NotNull
    @Column(name = "para_venta")
    private boolean paraVenta;
    @Basic(optional = false)
    @NotNull
    @Column(name = "para_consumo")
    private boolean paraConsumo;
    @Size(max = 80)
    @Column(name = "ruta_img")
    private String rutaImg;
    @Basic(optional = false)
    @NotNull
    @Column(name = "compuesto")
    private boolean compuesto;
    @Basic(optional = false)
    @NotNull
    @Column(name = "venta_agranel")
    private boolean ventaAgranel;
    @Size(max = 50)
    @Column(name = "creado_por")
    private String creadoPor;
    @Basic(optional = false)
    @NotNull
    @Column(name = "perecedero")
    private boolean perecedero;
    @Basic(optional = false)
    @NotNull
    @Column(name = "habilitado")
    private boolean habilitado;
    @Size(max = 20)
    @Column(name = "nombre_unidad_base")
    private String nombreUnidadBase;
    @Column(name = "metodo_de_costeo")
    private Integer metodoDeCosteo;
    @Column(name = "dias_vencimiento")
    private Integer diasVencimiento;

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "codigo")
    private Integer codigo;
    @Column(name = "categoria")
    private Integer categoria;
    /** Envase retornable que lleva cada unidad base (null = desechable). */
    @Column(name = "envase")
    private Integer envase;
    /**
     * Código del suplidor al que normalmente se le compra (null = sin suplidor
     * principal). Como envase y categoría, el código y no la entidad: el
     * artículo se lee en todas partes y no necesita cargar el suplidor.
     */
    @Column(name = "proveedor_principal")
    private Integer proveedorPrincipal;
    @Column(name = "sub_categoria")
    private Integer subCategoria;
    // @Max(value=?)  @Min(value=?)//if you know range of your decimal fields consider using these annotations to enforce field validation
    @Column(name = "existencia")
    private BigDecimal existencia;
    @Column(name = "maximo")
    private BigDecimal maximo;
    @Column(name = "minimo")
    private BigDecimal minimo;
    @Column(name = "precio_compra")
    private BigDecimal precioCompra;
    @Column(name = "precio_venta")
    private BigDecimal precioVenta;
    @Column(name = "precio_venta_con_itbis")
    private BigDecimal precioVentaConItbis;
    @Column(name = "precio_venta_anterior")
    private BigDecimal precioVentaAnterior;
    @Column(name = "tipo_articulo")
    private Integer tipoArticulo;
    @Column(name = "margen_beneficio")
    private BigDecimal margenBeneficio;
    @Column(name = "porciento_utilidad")
    private BigDecimal porcientoUtilidad;
    @Column(name = "linea_articulo")
    private Integer lineaArticulo;
    @Column(name = "secuencia_documento")
    private Integer secuenciaDocumento;
    @Column(name = "itbis_gravado")
    private BigDecimal itbisGravado;
    // Las dos fechas las pone MySQL (DEFAULT / ON UPDATE CURRENT_TIMESTAMP):
    // Hibernate no las escribe, así la de creación no se pierde al editar.
    @Column(name = "fecha_creacion", insertable = false, updatable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;
    @Column(name = "fecha_actualizacion", insertable = false, updatable = false)
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaActualizacion;
    @Column(name = "fecha_vencimiento")
    @Temporal(TemporalType.DATE)
    private Date fechaVencimiento;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleEntradaInventario> detalleEntradaInventarioCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleFacturaDeVenta> detalleFacturaDeVentaCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleTrasladoInventario> detalleTrasladoInventarioCollection;
    @OneToMany(mappedBy = "articulo")
    private Collection<DetalleFacturaDeCompra> detalleFacturaDeCompraCollection;
    @JoinColumn(name = "unidad_base", referencedColumnName = "codigo")
    @ManyToOne
    private Unidad unidadBase;
    @JoinColumn(name = "unidad_de_venta", referencedColumnName = "codigo")
    @ManyToOne
    private UnidadDeVenta unidadDeVenta;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleMerma> detalleMermaCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleAjusteInventario> detalleAjusteInventarioCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleRecepcionMercancia> detalleRecepcionMercanciaCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<MovimientoInventario> movimientoInventarioCollection;
    @OneToMany(mappedBy = "articulo")
    private Collection<DetalleOrdendeDeCompra> detalleOrdendeDeCompraCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<ArticuloAlmacen> articuloAlmacenCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<DetalleSalidaInventario> detalleSalidaInventarioCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "articulo")
    private Collection<ArticuloEmpaque> articuloEmpaqueCollection;

    public Articulo() {
    }

    public Articulo(Integer codigo) {
        this.codigo = codigo;
    }

    public Articulo(Integer codigo, int numero, boolean exentoItbis, boolean inventariable, boolean permitirVentaSinExistencia, boolean paraVenta, boolean paraConsumo, boolean compuesto, boolean ventaAgranel, boolean perecedero, boolean habilitado) {
        this.codigo = codigo;
        this.numero = numero;
        this.exentoItbis = exentoItbis;
        this.inventariable = inventariable;
        this.permitirVentaSinExistencia = permitirVentaSinExistencia;
        this.paraVenta = paraVenta;
        this.paraConsumo = paraConsumo;
        this.compuesto = compuesto;
        this.ventaAgranel = ventaAgranel;
        this.perecedero = perecedero;
        this.habilitado = habilitado;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public void setCodigo(Integer codigo) {
        this.codigo = codigo;
    }


    public String getCodigoDeBarra() {
        return codigoDeBarra;
    }

    public void setCodigoDeBarra(String codigoDeBarra) {
        this.codigoDeBarra = codigoDeBarra;
    }

    public Integer getCategoria() {
        return categoria;
    }

    public Integer getProveedorPrincipal() {
        return proveedorPrincipal;
    }

    public void setProveedorPrincipal(Integer proveedorPrincipal) {
        this.proveedorPrincipal = proveedorPrincipal;
    }

    public Integer getEnvase() {
        return envase;
    }

    public void setEnvase(Integer envase) {
        this.envase = envase;
    }

    public void setCategoria(Integer categoria) {
        this.categoria = categoria;
    }

    public Integer getSubCategoria() {
        return subCategoria;
    }

    public void setSubCategoria(Integer subCategoria) {
        this.subCategoria = subCategoria;
    }

    public BigDecimal getExistencia() {
        return existencia;
    }

    public void setExistencia(BigDecimal existencia) {
        this.existencia = existencia;
    }

    public BigDecimal getMaximo() {
        return maximo;
    }

    public void setMaximo(BigDecimal maximo) {
        this.maximo = maximo;
    }

    public BigDecimal getMinimo() {
        return minimo;
    }

    public void setMinimo(BigDecimal minimo) {
        this.minimo = minimo;
    }

    public BigDecimal getPrecioCompra() {
        return precioCompra;
    }

    public void setPrecioCompra(BigDecimal precioCompra) {
        this.precioCompra = precioCompra;
    }

    public BigDecimal getPrecioVenta() {
        return precioVenta;
    }

    public void setPrecioVenta(BigDecimal precioVenta) {
        this.precioVenta = precioVenta;
    }

    public BigDecimal getPrecioVentaConItbis() {
        return precioVentaConItbis;
    }

    public void setPrecioVentaConItbis(BigDecimal precioVentaConItbis) {
        this.precioVentaConItbis = precioVentaConItbis;
    }

    public BigDecimal getPrecioVentaAnterior() {
        return precioVentaAnterior;
    }

    public void setPrecioVentaAnterior(BigDecimal precioVentaAnterior) {
        this.precioVentaAnterior = precioVentaAnterior;
    }

    public boolean getExentoItbis() {
        return exentoItbis;
    }

    public void setExentoItbis(boolean exentoItbis) {
        this.exentoItbis = exentoItbis;
    }


    public boolean getPermitirVentaSinExistencia() {
        return permitirVentaSinExistencia;
    }

    public void setPermitirVentaSinExistencia(boolean permitirVentaSinExistencia) {
        this.permitirVentaSinExistencia = permitirVentaSinExistencia;
    }

    public Integer getTipoArticulo() {
        return tipoArticulo;
    }

    public void setTipoArticulo(Integer tipoArticulo) {
        this.tipoArticulo = tipoArticulo;
    }

    public BigDecimal getMargenBeneficio() {
        return margenBeneficio;
    }

    public void setMargenBeneficio(BigDecimal margenBeneficio) {
        this.margenBeneficio = margenBeneficio;
    }

    public BigDecimal getPorcientoUtilidad() {
        return porcientoUtilidad;
    }

    public void setPorcientoUtilidad(BigDecimal porcientoUtilidad) {
        this.porcientoUtilidad = porcientoUtilidad;
    }


    public Integer getLineaArticulo() {
        return lineaArticulo;
    }

    public void setLineaArticulo(Integer lineaArticulo) {
        this.lineaArticulo = lineaArticulo;
    }

    public String getNombreLinea() {
        return nombreLinea;
    }

    public void setNombreLinea(String nombreLinea) {
        this.nombreLinea = nombreLinea;
    }

    public boolean getParaVenta() {
        return paraVenta;
    }

    public void setParaVenta(boolean paraVenta) {
        this.paraVenta = paraVenta;
    }

    public boolean getParaConsumo() {
        return paraConsumo;
    }

    public void setParaConsumo(boolean paraConsumo) {
        this.paraConsumo = paraConsumo;
    }

    public String getRutaImg() {
        return rutaImg;
    }

    public void setRutaImg(String rutaImg) {
        this.rutaImg = rutaImg;
    }


    public Integer getSecuenciaDocumento() {
        return secuenciaDocumento;
    }

    public void setSecuenciaDocumento(Integer secuenciaDocumento) {
        this.secuenciaDocumento = secuenciaDocumento;
    }

    public BigDecimal getItbisGravado() {
        return itbisGravado;
    }

    public void setItbisGravado(BigDecimal itbisGravado) {
        this.itbisGravado = itbisGravado;
    }

    public boolean getVentaAgranel() {
        return ventaAgranel;
    }

    public void setVentaAgranel(boolean ventaAgranel) {
        this.ventaAgranel = ventaAgranel;
    }

    public String getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(String creadoPor) {
        this.creadoPor = creadoPor;
    }

    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public Date getFechaActualizacion() {
        return fechaActualizacion;
    }


    public Date getFechaVencimiento() {
        return fechaVencimiento;
    }

    public void setFechaVencimiento(Date fechaVencimiento) {
        this.fechaVencimiento = fechaVencimiento;
    }


    public String getNombreUnidadBase() {
        return nombreUnidadBase;
    }

    public void setNombreUnidadBase(String nombreUnidadBase) {
        this.nombreUnidadBase = nombreUnidadBase;
    }

    public Collection<DetalleEntradaInventario> getDetalleEntradaInventarioCollection() {
        return detalleEntradaInventarioCollection;
    }

    public void setDetalleEntradaInventarioCollection(Collection<DetalleEntradaInventario> detalleEntradaInventarioCollection) {
        this.detalleEntradaInventarioCollection = detalleEntradaInventarioCollection;
    }

    public Collection<DetalleFacturaDeVenta> getDetalleFacturaDeVentaCollection() {
        return detalleFacturaDeVentaCollection;
    }

    public void setDetalleFacturaDeVentaCollection(Collection<DetalleFacturaDeVenta> detalleFacturaDeVentaCollection) {
        this.detalleFacturaDeVentaCollection = detalleFacturaDeVentaCollection;
    }

    public Collection<DetalleTrasladoInventario> getDetalleTrasladoInventarioCollection() {
        return detalleTrasladoInventarioCollection;
    }

    public void setDetalleTrasladoInventarioCollection(Collection<DetalleTrasladoInventario> detalleTrasladoInventarioCollection) {
        this.detalleTrasladoInventarioCollection = detalleTrasladoInventarioCollection;
    }

    public Collection<DetalleFacturaDeCompra> getDetalleFacturaDeCompraCollection() {
        return detalleFacturaDeCompraCollection;
    }

    public void setDetalleFacturaDeCompraCollection(Collection<DetalleFacturaDeCompra> detalleFacturaDeCompraCollection) {
        this.detalleFacturaDeCompraCollection = detalleFacturaDeCompraCollection;
    }

    public Unidad getUnidadBase() {
        return unidadBase;
    }

    public void setUnidadBase(Unidad unidadBase) {
        this.unidadBase = unidadBase;
    }

    public UnidadDeVenta getUnidadDeVenta() {
        return unidadDeVenta;
    }

    public void setUnidadDeVenta(UnidadDeVenta unidadDeVenta) {
        this.unidadDeVenta = unidadDeVenta;
    }

    public Collection<DetalleMerma> getDetalleMermaCollection() {
        return detalleMermaCollection;
    }

    public void setDetalleMermaCollection(Collection<DetalleMerma> detalleMermaCollection) {
        this.detalleMermaCollection = detalleMermaCollection;
    }

    public Collection<DetalleAjusteInventario> getDetalleAjusteInventarioCollection() {
        return detalleAjusteInventarioCollection;
    }

    public void setDetalleAjusteInventarioCollection(Collection<DetalleAjusteInventario> detalleAjusteInventarioCollection) {
        this.detalleAjusteInventarioCollection = detalleAjusteInventarioCollection;
    }

    public Collection<DetalleRecepcionMercancia> getDetalleRecepcionMercanciaCollection() {
        return detalleRecepcionMercanciaCollection;
    }

    public void setDetalleRecepcionMercanciaCollection(Collection<DetalleRecepcionMercancia> detalleRecepcionMercanciaCollection) {
        this.detalleRecepcionMercanciaCollection = detalleRecepcionMercanciaCollection;
    }

    public Collection<MovimientoInventario> getMovimientoInventarioCollection() {
        return movimientoInventarioCollection;
    }

    public void setMovimientoInventarioCollection(Collection<MovimientoInventario> movimientoInventarioCollection) {
        this.movimientoInventarioCollection = movimientoInventarioCollection;
    }

    public Collection<DetalleOrdendeDeCompra> getDetalleOrdendeDeCompraCollection() {
        return detalleOrdendeDeCompraCollection;
    }

    public void setDetalleOrdendeDeCompraCollection(Collection<DetalleOrdendeDeCompra> detalleOrdendeDeCompraCollection) {
        this.detalleOrdendeDeCompraCollection = detalleOrdendeDeCompraCollection;
    }

    public Collection<ArticuloAlmacen> getArticuloAlmacenCollection() {
        return articuloAlmacenCollection;
    }

    public void setArticuloAlmacenCollection(Collection<ArticuloAlmacen> articuloAlmacenCollection) {
        this.articuloAlmacenCollection = articuloAlmacenCollection;
    }

    public Collection<DetalleSalidaInventario> getDetalleSalidaInventarioCollection() {
        return detalleSalidaInventarioCollection;
    }

    public void setDetalleSalidaInventarioCollection(Collection<DetalleSalidaInventario> detalleSalidaInventarioCollection) {
        this.detalleSalidaInventarioCollection = detalleSalidaInventarioCollection;
    }

    public Collection<ArticuloEmpaque> getArticuloEmpaqueCollection() {
        return articuloEmpaqueCollection;
    }

    public void setArticuloEmpaqueCollection(Collection<ArticuloEmpaque> articuloEmpaqueCollection) {
        this.articuloEmpaqueCollection = articuloEmpaqueCollection;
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
        if (!(object instanceof Articulo)) {
            return false;
        }
        Articulo other = (Articulo) object;
        if ((this.codigo == null && other.codigo != null) || (this.codigo != null && !this.codigo.equals(other.codigo))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return descripcion;
    }

    public int getNumero() {
        return numero;
    }

    public void setNumero(int numero) {
        this.numero = numero;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }


    public boolean getInventariable() {
        return inventariable;
    }

    public void setInventariable(boolean inventariable) {
        this.inventariable = inventariable;
    }

    public String getModelo() {
        return modelo;
    }

    public void setModelo(String modelo) {
        this.modelo = modelo;
    }

    public String getMarca() {
        return marca;
    }

    public void setMarca(String marca) {
        this.marca = marca;
    }

    public boolean getCompuesto() {
        return compuesto;
    }

    public void setCompuesto(boolean compuesto) {
        this.compuesto = compuesto;
    }

    public boolean getPerecedero() {
        return perecedero;
    }

    public void setPerecedero(boolean perecedero) {
        this.perecedero = perecedero;
    }

    public boolean getHabilitado() {
        return habilitado;
    }

    public void setHabilitado(boolean habilitado) {
        this.habilitado = habilitado;
    }

    public Integer getMetodoDeCosteo() {
        return metodoDeCosteo;
    }

    public void setMetodoDeCosteo(Integer metodoDeCosteo) {
        this.metodoDeCosteo = metodoDeCosteo;
    }

    public Integer getDiasVencimiento() {
        return diasVencimiento;
    }

    public void setDiasVencimiento(Integer diasVencimiento) {
        this.diasVencimiento = diasVencimiento;
    }
    

    // ===== Control de lotes =====
    /** Si true, la existencia se lleva por lote (con vencimiento) y las salidas usan FEFO. */
    @Column(name = "controla_lote")
    private boolean controlaLote;

    public boolean isControlaLote() {
        return controlaLote;
    }

    public void setControlaLote(boolean controlaLote) {
        this.controlaLote = controlaLote;
    }
}
