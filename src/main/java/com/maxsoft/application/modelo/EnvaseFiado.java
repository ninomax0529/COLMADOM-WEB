package com.maxsoft.application.modelo;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Un movimiento de envases fiados a un cliente (kardex por cliente y
 * envase): + se le fía al venderle a crédito sin traer el vacío, - lo
 * devuelve.
 */
@Entity
@Table(name = "envase_fiado")
public class EnvaseFiado {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @Column(name = "cliente", nullable = false)
    private Integer cliente;

    @Column(name = "envase", nullable = false)
    private Integer envase;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    /** + se le fía, - lo devuelve. */
    @Column(name = "cantidad", nullable = false)
    private int cantidad;

    /** Lo que debe el cliente de ese envase después del movimiento. */
    @Column(name = "saldo", nullable = false)
    private int saldo;

    @Column(name = "factura")
    private Integer factura;

    @Column(name = "comentario")
    private String comentario;

    @Column(name = "usuario")
    private String usuario;

    public EnvaseFiado() {
    }

    public EnvaseFiado(Integer cliente, Integer envase, int cantidad, int saldo, Integer factura, String comentario,
            String usuario) {
        this.cliente = cliente;
        this.envase = envase;
        this.fecha = LocalDateTime.now();
        this.cantidad = cantidad;
        this.saldo = saldo;
        this.factura = factura;
        this.comentario = comentario != null && comentario.length() > 200 ? comentario.substring(0, 200) : comentario;
        this.usuario = usuario;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public Integer getCliente() {
        return cliente;
    }

    public Integer getEnvase() {
        return envase;
    }

    public LocalDateTime getFecha() {
        return fecha;
    }

    public int getCantidad() {
        return cantidad;
    }

    public int getSaldo() {
        return saldo;
    }

    public Integer getFactura() {
        return factura;
    }

    public String getComentario() {
        return comentario;
    }

    public String getUsuario() {
        return usuario;
    }
}
