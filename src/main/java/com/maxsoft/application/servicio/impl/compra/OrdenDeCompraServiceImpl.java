/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.repo.OrdenDeCompraRepo;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class OrdenDeCompraServiceImpl implements OrdenDeCompraService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    @Autowired
    OrdenDeCompraRepo repo;
    
    @Override
    public List<OrdenDeCompra> getLista() {
       return repo.findAll();
    }

    @Override
    public List<OrdenDeCompra> getListarPendientes() {
       return  repo.pendientesDeFacturacion();
    }

    @Override
    public Optional<OrdenDeCompra> buscarPorCodigo(Integer codigo) {
       return repo.findById(codigo);
    }

    @Override
    public Optional<OrdenDeCompra> buscarPorCodigoConDetalles(Integer codigo) {
      throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public OrdenDeCompra guardar(OrdenDeCompra orden) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.COMPRA_ORDENES);
       return repo.save(orden);
    }

    @Override
    public OrdenDeCompra autorizarOrden(Integer codigoOrden, Integer idAutorizador, String nombreAutorizador) {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    static final int MIN_MOTIVO = 5;

    /**
     * Anula la orden. Una orden recibida completa no se anula (se anula la
     * recepción); a una PARCIAL se le cancela lo pendiente y lo recibido se queda.
     */
    @Override
    @org.springframework.transaction.annotation.Transactional(rollbackFor = Exception.class)
    public OrdenDeCompra anularOrden(Integer codigoOrden, String motivo) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.COMPRA_ORDENES);

        if (motivo == null || motivo.trim().length() < MIN_MOTIVO) {
            throw new IllegalArgumentException("Indique el motivo de la anulación (mínimo " + MIN_MOTIVO + " letras).");
        }
        OrdenDeCompra orden = repo.bloquear(codigoOrden)
                .orElseThrow(() -> new IllegalArgumentException("La orden de compra #" + codigoOrden + " no existe."));
        String num = orden.getNumero() != null ? orden.getNumero() : "#" + codigoOrden;
        if (Boolean.TRUE.equals(orden.getAnulada()) || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
            throw new IllegalStateException("La orden " + num + " ya está anulada.");
        }
        if ("COMPLETADA".equalsIgnoreCase(orden.getEstado()) || "SI".equalsIgnoreCase(orden.getCompletada())) {
            throw new IllegalStateException("La orden " + num
                    + " ya se recibió completa: para deshacerla anule la recepción de mercancía.");
        }

        orden.setAnulada(true);
        orden.setEstado("ANULADA");
        orden.setFechaAnulada(new java.util.Date());
        String nota = "ANULADA por " + usuarioActual.nombre(null) + ": " + motivo.trim();
        String comentario = orden.getComentario() != null && !orden.getComentario().isBlank()
                ? orden.getComentario() + " | " + nota : nota;
        orden.setComentario(comentario.length() > 255 ? comentario.substring(0, 255) : comentario);
        return repo.save(orden);
    }

    @Override
    public OrdenDeCompra registrarRecepcionParcial(Integer codigoOrden, Integer codigoDetalle, BigDecimal cantidadRecibida) {
        throw new UnsupportedOperationException("Not supported yet."); // Generated from nbfs://nbhost/SystemFileSystem/Templates/Classes/Code/GeneratedMethodBody
    }

    @Override
    public List<OrdenDeCompra> getListaOcPendiente() {
      return repo.getListaOcPendiente();
    }

    @Override
    public List<DetalleOrdendeDeCompra> getDetalle(int oc) {
       return repo.getDetalle(oc);
    }
    
}
