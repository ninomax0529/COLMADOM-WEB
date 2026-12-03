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
import jakarta.persistence.NamedQueries;
import jakarta.persistence.NamedQuery;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import jakarta.persistence.Temporal;
import jakarta.persistence.TemporalType;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import java.util.Collection;
import java.util.Date;

/**
 *
 * @author Maximiliano
 */
@Entity
@Table(name = "usuario")
@NamedQueries({
    @NamedQuery(name = "Usuario.findAll", query = "SELECT u FROM Usuario u")})
public class Usuario implements Serializable {

    @Size(max = 100)
    @Column(name = "nombre")
    private String nombre;
    @Size(max = 100)
    @Column(name = "tipo_usuario")
    private String tipoUsuario;
    /** Rol: Administrador, Supervisor o Cajero. */
    @jakarta.persistence.Enumerated(jakarta.persistence.EnumType.STRING)
    @Column(name = "rol", nullable = false, length = 20)
    private com.maxsoft.application.enums.RolUsuario rol = com.maxsoft.application.enums.RolUsuario.CAJERO;
    @Size(max = 25)
    @Column(name = "usuario")
    private String usuario;
    @Size(max = 80)
    @Column(name = "contrasena")
    private String contrasena;
    /** Al entrar se le obliga a poner una clave nueva (clave inicial o restablecida). */
    @Column(name = "debe_cambiar_clave", nullable = false)
    private boolean debeCambiarClave;
    /** Intentos fallidos seguidos de inicio de sesión. */
    @Column(name = "intentos_fallidos", nullable = false)
    private int intentosFallidos;
    /** Bloqueado por intentos fallidos hasta esta hora (null = no bloqueado). */
    @Column(name = "bloqueado_hasta")
    private java.time.LocalDateTime bloqueadoHasta;
    @Size(max = 50)
    @Column(name = "creado_por")
    private String creadoPor;
    @Basic(optional = false)
    @NotNull
    @Column(name = "habilitado")
    private boolean habilitado;
    @OneToMany(mappedBy = "usuario")
    private Collection<ReciboDeEgreso> reciboDeEgresoCollection;
    @OneToMany(mappedBy = "usuario")
    private Collection<ReciboDeIngreso> reciboDeIngresoCollection;

    private static final long serialVersionUID = 1L;
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "codigo")
    private Integer codigo;
    @Column(name = "fecha_creacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaCreacion;
    @Column(name = "fecha_actualizacion")
    @Temporal(TemporalType.TIMESTAMP)
    private Date fechaActualizacion;
    @OneToMany(mappedBy = "usuario")
    private Collection<FacturaDeCompra> facturaDeCompraCollection;
    @OneToMany(mappedBy = "usuario")
    private Collection<Documento> documentoCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "usuarioEnvia")
    private Collection<TrasladoInventario> trasladoInventarioCollection;
    @OneToMany(mappedBy = "usuarioRecibe")
    private Collection<TrasladoInventario> trasladoInventarioCollection1;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "usuario")
    private Collection<UsuarioRol> usuarioRolCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "usuario")
    private Collection<AjusteInventario> ajusteInventarioCollection;
    @OneToMany(mappedBy = "usuario")
    private Collection<Merma> mermaCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "usuario")
    private Collection<Rol> rolCollection;
    @OneToMany(mappedBy = "usuario")
    private Collection<SalidaInventario> salidaInventarioCollection;
    @OneToMany(mappedBy = "usuario")
    private Collection<EntradaInventario> entradaInventarioCollection;
    @OneToMany(cascade = CascadeType.ALL, mappedBy = "usuario")
    private Collection<RecepcionMercancia> recepcionMercanciaCollection;

    public Usuario() {
    }

    public Usuario(Integer codigo) {
        this.codigo = codigo;
    }

    public Usuario(Integer codigo, boolean habilitado) {
        this.codigo = codigo;
        this.habilitado = habilitado;
    }

    public Integer getCodigo() {
        return codigo;
    }

    public void setCodigo(Integer codigo) {
        this.codigo = codigo;
    }


    public String getTipoUsuario() {
        return tipoUsuario;
    }

    public void setTipoUsuario(String tipoUsuario) {
        this.tipoUsuario = tipoUsuario;
    }


    public Date getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(Date fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public String getCreadoPor() {
        return creadoPor;
    }

    public void setCreadoPor(String creadoPor) {
        this.creadoPor = creadoPor;
    }


    public Date getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(Date fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public Collection<FacturaDeCompra> getFacturaDeCompraCollection() {
        return facturaDeCompraCollection;
    }

    public void setFacturaDeCompraCollection(Collection<FacturaDeCompra> facturaDeCompraCollection) {
        this.facturaDeCompraCollection = facturaDeCompraCollection;
    }

    public Collection<Documento> getDocumentoCollection() {
        return documentoCollection;
    }

    public void setDocumentoCollection(Collection<Documento> documentoCollection) {
        this.documentoCollection = documentoCollection;
    }

    public Collection<TrasladoInventario> getTrasladoInventarioCollection() {
        return trasladoInventarioCollection;
    }

    public void setTrasladoInventarioCollection(Collection<TrasladoInventario> trasladoInventarioCollection) {
        this.trasladoInventarioCollection = trasladoInventarioCollection;
    }

    public Collection<TrasladoInventario> getTrasladoInventarioCollection1() {
        return trasladoInventarioCollection1;
    }

    public void setTrasladoInventarioCollection1(Collection<TrasladoInventario> trasladoInventarioCollection1) {
        this.trasladoInventarioCollection1 = trasladoInventarioCollection1;
    }

    public Collection<UsuarioRol> getUsuarioRolCollection() {
        return usuarioRolCollection;
    }

    public void setUsuarioRolCollection(Collection<UsuarioRol> usuarioRolCollection) {
        this.usuarioRolCollection = usuarioRolCollection;
    }

    public Collection<AjusteInventario> getAjusteInventarioCollection() {
        return ajusteInventarioCollection;
    }

    public void setAjusteInventarioCollection(Collection<AjusteInventario> ajusteInventarioCollection) {
        this.ajusteInventarioCollection = ajusteInventarioCollection;
    }

    public Collection<Merma> getMermaCollection() {
        return mermaCollection;
    }

    public void setMermaCollection(Collection<Merma> mermaCollection) {
        this.mermaCollection = mermaCollection;
    }

    public Collection<Rol> getRolCollection() {
        return rolCollection;
    }

    public void setRolCollection(Collection<Rol> rolCollection) {
        this.rolCollection = rolCollection;
    }

    public Collection<SalidaInventario> getSalidaInventarioCollection() {
        return salidaInventarioCollection;
    }

    public void setSalidaInventarioCollection(Collection<SalidaInventario> salidaInventarioCollection) {
        this.salidaInventarioCollection = salidaInventarioCollection;
    }

    public Collection<EntradaInventario> getEntradaInventarioCollection() {
        return entradaInventarioCollection;
    }

    public void setEntradaInventarioCollection(Collection<EntradaInventario> entradaInventarioCollection) {
        this.entradaInventarioCollection = entradaInventarioCollection;
    }

    public Collection<RecepcionMercancia> getRecepcionMercanciaCollection() {
        return recepcionMercanciaCollection;
    }

    public void setRecepcionMercanciaCollection(Collection<RecepcionMercancia> recepcionMercanciaCollection) {
        this.recepcionMercanciaCollection = recepcionMercanciaCollection;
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
        if (!(object instanceof Usuario)) {
            return false;
        }
        Usuario other = (Usuario) object;
        if ((this.codigo == null && other.codigo != null) || (this.codigo != null && !this.codigo.equals(other.codigo))) {
            return false;
        }
        return true;
    }

    @Override
    public String toString() {
        return nombre;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getUsuario() {
        return usuario;
    }

    public void setUsuario(String usuario) {
        this.usuario = usuario;
    }

    public String getContrasena() {
        return contrasena;
    }

    public void setContrasena(String contrasena) {
        this.contrasena = contrasena;
    }

    public com.maxsoft.application.enums.RolUsuario getRol() {
        return rol != null ? rol : com.maxsoft.application.enums.RolUsuario.CAJERO;
    }

    public void setRol(com.maxsoft.application.enums.RolUsuario rol) {
        this.rol = rol;
    }

    public boolean isDebeCambiarClave() {
        return debeCambiarClave;
    }

    public void setDebeCambiarClave(boolean debeCambiarClave) {
        this.debeCambiarClave = debeCambiarClave;
    }

    public int getIntentosFallidos() {
        return intentosFallidos;
    }

    public void setIntentosFallidos(int intentosFallidos) {
        this.intentosFallidos = intentosFallidos;
    }

    public java.time.LocalDateTime getBloqueadoHasta() {
        return bloqueadoHasta;
    }

    public void setBloqueadoHasta(java.time.LocalDateTime bloqueadoHasta) {
        this.bloqueadoHasta = bloqueadoHasta;
    }

    /** Bloqueado ahora mismo por intentos fallidos. */
    public boolean estaBloqueado() {
        return bloqueadoHasta != null && bloqueadoHasta.isAfter(java.time.LocalDateTime.now());
    }

    public boolean getHabilitado() {
        return habilitado;
    }

    public void setHabilitado(boolean habilitado) {
        this.habilitado = habilitado;
    }

    public Collection<ReciboDeEgreso> getReciboDeEgresoCollection() {
        return reciboDeEgresoCollection;
    }

    public void setReciboDeEgresoCollection(Collection<ReciboDeEgreso> reciboDeEgresoCollection) {
        this.reciboDeEgresoCollection = reciboDeEgresoCollection;
    }

    public Collection<ReciboDeIngreso> getReciboDeIngresoCollection() {
        return reciboDeIngresoCollection;
    }

    public void setReciboDeIngresoCollection(Collection<ReciboDeIngreso> reciboDeIngresoCollection) {
        this.reciboDeIngresoCollection = reciboDeIngresoCollection;
    }
    
}
