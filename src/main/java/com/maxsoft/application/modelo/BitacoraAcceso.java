package com.maxsoft.application.modelo;

import com.maxsoft.application.enums.EventoAcceso;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;
import java.time.LocalDateTime;

/**
 * Un registro de la bitácora de acceso: quién entró, salió, falló la clave,
 * quedó bloqueado, autorizó como supervisor o cambió su clave.
 */
@Entity
@Table(name = "bitacora_acceso")
public class BitacoraAcceso {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "codigo")
    private Integer codigo;

    @Column(name = "fecha", nullable = false)
    private LocalDateTime fecha;

    /** El usuario que se escribió (puede no existir). */
    @Column(name = "usuario", nullable = false, length = 60)
    private String usuario;

    /** El usuario real, si existe. */
    @Column(name = "codigo_usuario")
    private Integer codigoUsuario;

    @Enumerated(EnumType.STRING)
    @Column(name = "evento", nullable = false, length = 25)
    private EventoAcceso evento;

    @Column(name = "detalle", length = 200)
    private String detalle;

    @Column(name = "ip", length = 45)
    private String ip;

    public Integer getCodigo() {
        return codigo;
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

    public Integer getCodigoUsuario() {
        return codigoUsuario;
    }

    public void setCodigoUsuario(Integer codigoUsuario) {
        this.codigoUsuario = codigoUsuario;
    }

    public EventoAcceso getEvento() {
        return evento;
    }

    public void setEvento(EventoAcceso evento) {
        this.evento = evento;
    }

    public String getDetalle() {
        return detalle;
    }

    public void setDetalle(String detalle) {
        this.detalle = detalle;
    }

    public String getIp() {
        return ip;
    }

    public void setIp(String ip) {
        this.ip = ip;
    }
}
