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

        String problema = ClienteService.problema(obj);
        if (problema != null) {
            throw new IllegalArgumentException(problema);
        }
        boolean esNuevo = obj.getCodigo() == null;
        obj.setNombre(ClienteService.normalizarNombre(obj.getNombre()));
        obj.setCedula(ClienteService.normalizarCedula(obj.getCedula()));
        obj.setApodo(vacioANull(obj.getApodo()));
        obj.setCelular(vacioANull(obj.getCelular()));
        obj.setDireccion(vacioANull(obj.getDireccion()));
        obj.setLugarDeTrabajo(vacioANull(obj.getLugarDeTrabajo()));
        obj.setReferencia(vacioANull(obj.getReferencia()));
        if (obj.getHabilitado() == null) {
            obj.setHabilitado(Boolean.TRUE);
        }

        // PUBLICO GENERAL es el cliente de contado y se busca por su nombre:
        // si se renombra o deshabilita, el POS no puede vender de contado
        String nombreAntes = esNuevo ? null : repo.leerNombre(obj.getCodigo());
        if (nombreAntes != null && NOMBRE_CLIENTE_GENERICO.equalsIgnoreCase(nombreAntes.trim())) {
            if (!NOMBRE_CLIENTE_GENERICO.equals(obj.getNombre())) {
                throw new IllegalArgumentException(NOMBRE_CLIENTE_GENERICO
                        + " es el cliente de las ventas de contado: no se le puede cambiar el nombre.");
            }
            if (Boolean.FALSE.equals(obj.getHabilitado())) {
                throw new IllegalArgumentException(NOMBRE_CLIENTE_GENERICO
                        + " es el cliente de las ventas de contado: no se puede deshabilitar.");
            }
        }
        if (repo.contarOtrosConNombre(obj.getNombre(), obj.getCodigo()) > 0) {
            throw new IllegalArgumentException("Ya hay otro cliente llamado " + obj.getNombre()
                    + ". Póngale el apellido o el apodo para distinguirlos.");
        }
        if (obj.getCedula() != null && repo.contarOtrosConCedula(obj.getCedula(), obj.getCodigo()) > 0) {
            throw new IllegalArgumentException("Ya hay otro cliente con la cédula " + obj.getCedula() + ".");
        }

        // Fecha de creación y quién lo creó solo la primera vez
        String quien = usuarioActual.nombre(usuario);
        java.util.Date ahora = new java.util.Date();
        if (esNuevo) {
            obj.setFechaCreacion(ahora);
            obj.setCreadoPor(quien);
        } else if (obj.getFechaCreacion() == null) {
            repo.findById(obj.getCodigo()).map(Cliente::getFechaCreacion).ifPresent(obj::setFechaCreacion);
        }
        obj.setFechaActualizacion(ahora);
        obj.setActualizadoPor(quien);

        // Todo cliente nuevo nace con el límite inicial de Configuración
        if (esNuevo && obj.getLimiteCredito() == null) {
            obj.setLimiteCredito(limiteInicial());
            if (motivoCambioLimite == null || motivoCambioLimite.isBlank()) {
                motivoCambioLimite = "Límite inicial (Configuración)";
            }
        }

        BigDecimal nuevo = obj.getLimiteCredito();
        // Límite que tenía antes de este cambio (null si el cliente es nuevo)
        BigDecimal anterior = esNuevo ? null : repo.leerLimiteCredito(obj.getCodigo());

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
    @Transactional(rollbackFor = Exception.class)
    public Cliente crearRapido(String nombre, String apodo, String celular, String direccion,
            BigDecimal limiteCredito, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.VENTA_CLIENTE_RAPIDO);
        if (limiteCredito != null) {
            permisos.exigir(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR);
            if (limiteCredito.signum() < 0) {
                throw new IllegalArgumentException("El límite de crédito no puede ser negativo.");
            }
        }

        String nom = nombre != null ? nombre.trim().replaceAll("\\s+", " ").toUpperCase() : "";
        if (nom.isEmpty()) {
            throw new IllegalArgumentException("Escriba el nombre del cliente.");
        }
        if (NOMBRE_CLIENTE_GENERICO.equalsIgnoreCase(nom)) {
            throw new IllegalArgumentException(NOMBRE_CLIENTE_GENERICO + " ya existe y no se le fía.");
        }
        if (repo.findFirstByNombreIgnoreCaseOrderByCodigoAsc(nom).isPresent()) {
            throw new IllegalArgumentException("Ya hay un cliente llamado " + nom
                    + ". Búsquelo en la lista o póngale el apellido o el apodo.");
        }

        String quien = usuarioActual.nombre(usuario);
        java.util.Date ahora = new java.util.Date();
        Cliente c = new Cliente();
        c.setNombre(nom);
        c.setApodo(vacioANull(apodo));
        c.setCelular(vacioANull(celular));
        c.setDireccion(vacioANull(direccion));
        c.setLimiteCredito(limiteCredito);
        c.setHabilitado(Boolean.TRUE);
        c.setCreadoPor(quien);
        c.setActualizadoPor(quien);
        c.setFechaCreacion(ahora);
        c.setFechaActualizacion(ahora);

        // Sin límite escrito (el cajero no puede ponerlo) nace con el de Configuración
        String motivo = "Límite inicial (creado en el POS)";
        if (limiteCredito == null) {
            c.setLimiteCredito(limiteInicial());
            motivo = "Límite inicial de Configuración (creado en el POS)";
        }

        Cliente guardado = repo.save(c);
        // Directo al histórico: el cajero no tiene permiso de editar clientes
        com.maxsoft.application.modelo.HistorialLimiteCredito h = new com.maxsoft.application.modelo.HistorialLimiteCredito();
        h.setCliente(guardado);
        h.setLimiteAnterior(null);
        h.setLimiteNuevo(guardado.getLimiteCredito());
        h.setMotivo(motivo);
        h.setUsuario(quien);
        h.setFecha(ahora);
        historialLimiteRepo.save(h);
        return guardado;
    }

    @Autowired
    com.maxsoft.application.repo.HistorialLimiteCreditoRepo historialLimiteRepo;

    @Autowired
    com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion;

    /** Límite con el que nace un cliente nuevo (Configuración, Ventas / POS). */
    @Override
    public BigDecimal limiteInicial() {
        return configuracion.decimal(com.maxsoft.application.enums.Parametro.CXC_LIMITE_INICIAL);
    }

    private static String vacioANull(String s) {
        return s == null || s.isBlank() ? null : s.trim();
    }

    @Override
    public java.util.Optional<Cliente> buscarPorCodigo(Integer codigo) {
        return codigo == null ? java.util.Optional.empty() : repo.findById(codigo);
    }

    @Override
    public java.util.Map<Integer, java.util.Date> ultimasCompras() {
        java.util.Map<Integer, java.util.Date> r = new java.util.HashMap<>();
        for (Object[] f : repo.ultimasCompras()) {
            if (f[1] instanceof java.util.Date d) {
                r.put(((Number) f[0]).intValue(), d);
            } else if (f[1] instanceof java.time.LocalDateTime ldt) {
                r.put(((Number) f[0]).intValue(), java.sql.Timestamp.valueOf(ldt));
            }
        }
        return r;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void cambiarHabilitado(Integer codigo, boolean habilitado) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.CLIENTE_EDITAR);
        Cliente c = repo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("El cliente " + codigo + " no existe."));
        if (!habilitado && c.getNombre() != null && NOMBRE_CLIENTE_GENERICO.equalsIgnoreCase(c.getNombre().trim())) {
            throw new IllegalArgumentException(NOMBRE_CLIENTE_GENERICO
                    + " es el cliente de las ventas de contado: no se puede deshabilitar.");
        }
        c.setHabilitado(habilitado);
        c.setFechaActualizacion(new java.util.Date());
        c.setActualizadoPor(usuarioActual.nombre(null));
        repo.save(c);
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
