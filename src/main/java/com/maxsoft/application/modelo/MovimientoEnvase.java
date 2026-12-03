package com.maxsoft.application.modelo;

import com.maxsoft.application.enums.TipoMovimientoEnvase;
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
import java.time.LocalDateTime;

/** Un movimiento de vacíos de un envase (kardex de envases). */
@Entity
@Table(name = "movimiento_envase")
public class MovimientoEnvase {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "envase", referencedColumnName = "codigo")
    private Envase envase;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    @Enumerated(EnumType.STRING)
    @Column(name = "tipo", nullable = false)
    private TipoMovimientoEnvase tipo;

    /** + entra, - sale. */
    @Column(name = "cantidad", nullable = false)
    private int cantidad;

    /** Vacíos después del movimiento. */
    @Column(name = "saldo", nullable = false)
    private int saldo;

    @Column(name = "comentario")
    private String comentario;

    @Column(name = "usuario")
    private String usuario;

    /** Factura de venta que lo originó (vacíos que trajo el cliente), si aplica. */
    @Column(name = "factura")
    private Integer factura;

    public Integer getFactura() {
        return factura;
    }

    public void setFactura(Integer factura) {
        this.factura = factura;
    }

    /** Recepción de mercancía en que el camión del proveedor se llevó los vacíos, si aplica. */
    @Column(name = "recepcion")
    private Integer recepcion;

    public Integer getRecepcion() {
        return recepcion;
    }

    public void setRecepcion(Integer recepcion) {
        this.recepcion = recepcion;
    }

    public MovimientoEnvase() {
    }

    public MovimientoEnvase(Envase envase, LocalDateTime fecha, TipoMovimientoEnvase tipo, int cantidad, int saldo,
            String comentario, String usuario) {
        this.envase = envase;
        this.fecha = fecha;
        this.tipo = tipo;
        this.cantidad = cantidad;
        this.saldo = saldo;
        this.comentario = comentario;
        this.usuario = usuario;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public Envase getEnvase() {
        return envase;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public TipoMovimientoEnvase getTipo() {
        return tipo;
    }

    public int getCantidad() {
        return cantidad;
    }

    public int getSaldo() {
        return saldo;
    }

    public String getComentario() {
        return comentario;
    }

    public String getUsuario() {
        return usuario;
    }
}
