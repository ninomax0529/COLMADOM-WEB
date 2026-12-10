/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.dto;

import com.maxsoft.application.modelo.TipoDocumento;
import com.maxsoft.application.modelo.TipoMovimiento;
import java.math.BigDecimal;
import java.util.List;

public class SolicitudDevolucionDto {

    private TipoDocumento tipoDocumento;
    private TipoMovimiento tipoMovimiento;
    private Integer idFactura;
    private String motivo;
    private String usuario;
    private List<ItemDevolucionDto> items;
    /**
     * Parte del reembolso por el datáfono y por transferencia (null o cero = no
     * se usa); el resto del reembolso se da en efectivo.
     */
    private BigDecimal reembolsoTarjeta;
    private String referenciaTarjeta;
    private BigDecimal reembolsoTransferencia;
    private String referenciaTransferencia;

    public BigDecimal getReembolsoTarjeta() {
        return reembolsoTarjeta;
    }

    public void setReembolsoTarjeta(BigDecimal reembolsoTarjeta) {
        this.reembolsoTarjeta = reembolsoTarjeta;
    }

    public String getReferenciaTarjeta() {
        return referenciaTarjeta;
    }

    public void setReferenciaTarjeta(String referenciaTarjeta) {
        this.referenciaTarjeta = referenciaTarjeta;
    }

    public BigDecimal getReembolsoTransferencia() {
        return reembolsoTransferencia;
    }

    public void setReembolsoTransferencia(BigDecimal reembolsoTransferencia) {
        this.reembolsoTransferencia = reembolsoTransferencia;
    }

    public String getReferenciaTransferencia() {
        return referenciaTransferencia;
    }

    public void setReferenciaTransferencia(String referenciaTransferencia) {
        this.referenciaTransferencia = referenciaTransferencia;
    }

    public static class ItemDevolucionDto {

        private Integer idDetalleFactura;
        private Integer idArticulo;
        private BigDecimal cantidadADevolver;

        public Integer getIdDetalleFactura() {
            return idDetalleFactura;
        }

        public void setIdDetalleFactura(Integer idDetalleFactura) {
            this.idDetalleFactura = idDetalleFactura;
        }

        public Integer getIdArticulo() {
            return idArticulo;
        }

        public void setIdArticulo(Integer idArticulo) {
            this.idArticulo = idArticulo;
        }

        public BigDecimal getCantidadADevolver() {
            return cantidadADevolver;
        }

        public void setCantidadADevolver(BigDecimal cantidadADevolver) {
            this.cantidadADevolver = cantidadADevolver;
        }
    }

    public Integer getIdFactura() {
        return idFactura;
    }

    public void setIdFactura(Integer idFactura) {
        this.idFactura = idFactura;
    }

    public String getMotivo() {
        return motivo;
    }

    public void setMotivo(String motivo) {
        this.motivo = motivo;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public List<ItemDevolucionDto> getItems() {
        return items;
    }

    public void setItems(List<ItemDevolucionDto> items) {
        this.items = items;
    }

    /**
     * @return the tipoDocumento
     */
    public TipoDocumento getTipoDocumento() {
        return tipoDocumento;
    }

    /**
     * @param tipoDocumento the tipoDocumento to set
     */
    public void setTipoDocumento(TipoDocumento tipoDocumento) {
        this.tipoDocumento = tipoDocumento;
    }

    /**
     * @return the tipoMovimiento
     */
    public TipoMovimiento getTipoMovimiento() {
        return tipoMovimiento;
    }

    /**
     * @param tipoMovimiento the tipoMovimiento to set
     */
    public void setTipoMovimiento(TipoMovimiento tipoMovimiento) {
        this.tipoMovimiento = tipoMovimiento;
    }

}
