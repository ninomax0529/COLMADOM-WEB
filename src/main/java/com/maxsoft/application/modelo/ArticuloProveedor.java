package com.maxsoft.application.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.math.BigDecimal;

/**
 * Un suplidor que vende el artículo (pestaña «Datos de compra»). El de
 * prioridad 1 es el principal; los demás son alternos, en ese orden.
 */
@Entity
@Table(name = "articulo_proveedor")
public class ArticuloProveedor implements Serializable {

    private static final long serialVersionUID = 1L;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    /** Código del artículo. */
    @Column(name = "articulo", nullable = false)
    private Integer articulo;

    @ManyToOne(optional = false)
    @JoinColumn(name = "proveedor", nullable = false)
    private Proveedor proveedor;

    /** 1 = principal; 2, 3… alternos. */
    @Column(name = "prioridad", nullable = false)
    private Integer prioridad = 1;

    /** Referencia con que el suplidor identifica el artículo. */
    @Column(name = "codigo_en_proveedor", length = 50)
    private String codigoEnProveedor;

    /** Presentación en que se le compra (código de articulo_empaque); null = la de siempre. */
    @Column(name = "empaque")
    private Integer empaque;

    /** Lo mínimo que vende por pedido, en unidad base. */
    @Column(name = "cantidad_minima", precision = 12, scale = 2)
    private BigDecimal cantidadMinima;

    /** Descuento habitual (%). */
    @Column(name = "descuento", precision = 5, scale = 2)
    private BigDecimal descuento;

    public ArticuloProveedor() {
    }

    public ArticuloProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public boolean esPrincipal() {
        return prioridad != null && prioridad == 1;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public void setCodigo(Integer codigo) {
        this.codigo = codigo;
    }

    public Integer getArticulo() {
        return articulo;
    }

    public void setArticulo(Integer articulo) {
        this.articulo = articulo;
    }

    public Proveedor getProveedor() {
        return proveedor;
    }

    public void setProveedor(Proveedor proveedor) {
        this.proveedor = proveedor;
    }

    public Integer getPrioridad() {
        return prioridad;
    }

    public void setPrioridad(Integer prioridad) {
        this.prioridad = prioridad;
    }

    public String getCodigoEnProveedor() {
        return codigoEnProveedor;
    }

    public void setCodigoEnProveedor(String codigoEnProveedor) {
        this.codigoEnProveedor = codigoEnProveedor;
    }

    public Integer getEmpaque() {
        return empaque;
    }

    public void setEmpaque(Integer empaque) {
        this.empaque = empaque;
    }

    public BigDecimal getCantidadMinima() {
        return cantidadMinima;
    }

    public void setCantidadMinima(BigDecimal cantidadMinima) {
        this.cantidadMinima = cantidadMinima;
    }

    public BigDecimal getDescuento() {
        return descuento;
    }

    public void setDescuento(BigDecimal descuento) {
        this.descuento = descuento;
    }
}
