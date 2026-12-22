package com.maxsoft.application.modelo;

import jakarta.persistence.Basic;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotNull;
import java.io.Serializable;

/**
 * Registro único con datos internos del sistema. Los parámetros que cambia el
 * administrador están en la Configuración general (tabla parametro_sistema) y
 * los datos del negocio en la tabla empresa.
 *
 * @author Maximiliano
 */
@Entity
@Table(name = "configuracion")
@NamedQueries({
    @NamedQuery(name = "Configuracion.findAll", query = "SELECT c FROM Configuracion c")})
public class Configuracion implements Serializable {

    private static final long serialVersionUID = 1L;
    @Id
    @Basic(optional = false)
    @NotNull
    @Column(name = "id")
    private Integer id;

    /** Cuándo se calculó por última vez la clasificación ABC (ver ClasificacionAbcService). */
    @Column(name = "abc_ultimo_calculo")
    private java.time.LocalDateTime abcUltimoCalculo;

    /** Cuándo corrió por última vez la reposición automática (ver ReposicionAutomatica). */
    @Column(name = "reposicion_ultima_ejecucion")
    private java.time.LocalDateTime reposicionUltimaEjecucion;

    public Configuracion() {
    }

    public java.time.LocalDateTime getReposicionUltimaEjecucion() {
        return reposicionUltimaEjecucion;
    }

    public void setReposicionUltimaEjecucion(java.time.LocalDateTime reposicionUltimaEjecucion) {
        this.reposicionUltimaEjecucion = reposicionUltimaEjecucion;
    }

    public Configuracion(Integer id) {
        this.id = id;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public java.time.LocalDateTime getAbcUltimoCalculo() {
        return abcUltimoCalculo;
    }

    public void setAbcUltimoCalculo(java.time.LocalDateTime abcUltimoCalculo) {
        this.abcUltimoCalculo = abcUltimoCalculo;
    }

    @Override
    public int hashCode() {
        return id != null ? id.hashCode() : 0;
    }

    @Override
    public boolean equals(Object object) {
        if (!(object instanceof Configuracion other)) {
            return false;
        }
        return id != null && id.equals(other.id);
    }

    @Override
    public String toString() {
        return "com.maxsoft.application.modelo.Configuracion[ id=" + id + " ]";
    }
}
