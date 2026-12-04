/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.venta;

import com.maxsoft.application.modelo.Cliente;
import com.maxsoft.application.repo.ClienteRepo;
import com.maxsoft.application.servicio.interfaces.cxc.CuentaPorCobrarService;
import com.maxsoft.application.servicio.interfaces.venta.ClienteService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ClienteServiceImpl implements ClienteService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    @Autowired
    ClienteRepo repo;

    @Autowired
    CuentaPorCobrarService cuentaPorCobrarService;

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Cliente guardar(Cliente obj) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR);
        return guardar(obj, usuarioActual.nombre(obj.getActualizadoPor()), null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public Cliente guardar(Cliente obj, String usuario, String motivoCambioLimite) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR);

        BigDecimal nuevo = obj.getLimiteCredito();
        if (nuevo != null && nuevo.signum() < 0) {
            throw new IllegalArgumentException("El límite de crédito no puede ser negativo.");
        }

        // Límite que tenía antes de este cambio (null si el cliente es nuevo)
        BigDecimal anterior = obj.getCodigo() != null ? repo.leerLimiteCredito(obj.getCodigo()) : null;

        Cliente guardado = repo.save(obj);

        boolean cambio = anterior == null ? nuevo != null
                : nuevo == null || anterior.compareTo(nuevo) != 0;
        if (cambio) {
            cuentaPorCobrarService.registrarCambioLimite(guardado.getCodigo(), anterior, nuevo,
                    motivoCambioLimite, usuario);
        }
        return guardado;
    }

    @Override
    public List<Cliente> getLista() {

        return repo.findAll();
    }

    /** Nombre del cliente de contado (ventas sin cliente de libreta). */
    public static final String NOMBRE_CLIENTE_GENERICO = "PUBLICO GENERAL";

    @Override
    public Cliente getClienteGenerico() {

        return repo.findFirstByNombreIgnoreCaseOrderByCodigoAsc(NOMBRE_CLIENTE_GENERICO)
                .orElseThrow(() -> new IllegalStateException(
                "No existe el cliente " + NOMBRE_CLIENTE_GENERICO
                + ". Créelo en Clientes para poder vender de contado."));
    }

}
