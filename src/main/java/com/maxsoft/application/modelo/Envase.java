package com.maxsoft.application.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.math.BigDecimal;
import java.util.Objects;

/**
 * Envase retornable (casco de cerveza, garrafón de agua): lo que se cobra de
 * depósito si el cliente no trae el vacío y cuántos vacíos hay en el colmado.
 */
@Entity
@Table(name = "envase")
public class Envase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @Column(name = "nombre", nullable = false)
    private String nombre;

    @Column(name = "deposito", nullable = false)
    private BigDecimal deposito = BigDecimal.ZERO;

    /** Solo la cambian los movimientos de envase (EnvaseService). */
    @Column(name = "existencia_vacios", nullable = false)
    private int existenciaVacios;

    @Column(name = "estado", nullable = false)
    private boolean estado = true;

    /**
     * Unidades del artículo que caben en un envase: el casco lleva 12
     * cervezas y es UN envase; el garrafón, 1. El depósito y los vacíos se
     * cuentan por envase.
     */
    @Column(name = "unidades_por_caja", nullable = false)
    private int unidadesPorCaja = 1;

    /** Artículo con que se cobra el depósito en la factura (no inventariable). */
    @Column(name = "articulo_deposito")
    private Integer articuloDeposito;

    public int getUnidadesPorCaja() {
        return unidadesPorCaja;
    }

    public void setUnidadesPorCaja(int unidadesPorCaja) {
        this.unidadesPorCaja = unidadesPorCaja;
    }

    public Integer getArticuloDeposito() {
        return articuloDeposito;
    }

    public void setArticuloDeposito(Integer articuloDeposito) {
        this.articuloDeposito = articuloDeposito;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public void setCodigo(Integer codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public BigDecimal getDeposito() {
        return deposito;
    }

    public void setDeposito(BigDecimal deposito) {
        this.deposito = deposito;
    }

    public int getExistenciaVacios() {
        return existenciaVacios;
    }

    public void setExistenciaVacios(int existenciaVacios) {
        this.existenciaVacios = existenciaVacios;
    }

    public boolean isEstado() {
        return estado;
    }

    public void setEstado(boolean estado) {
        this.estado = estado;
    }

    @Override
    public boolean equals(Object o) {
        return o instanceof Envase e && codigo != null && codigo.equals(e.codigo);
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(codigo);
    }

    @Override
    public String toString() {
        return nombre;
    }
}
