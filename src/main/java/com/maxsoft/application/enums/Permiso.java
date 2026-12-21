package com.maxsoft.application.enums;

import static com.maxsoft.application.enums.RolUsuario.AUDITOR;
import static com.maxsoft.application.enums.RolUsuario.CAJERO;
import static com.maxsoft.application.enums.RolUsuario.SUPERVISOR;

import java.util.Arrays;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/**
 * Catálogo de permisos del sistema. Cada uno abre una pantalla (VER) o deja
 * hacer una acción sensible (ACCION). El código es quien sabe qué revisa cada
 * permiso; la asignación a cada rol la cambia el administrador (tabla
 * permiso_rol) y, si no la cambió, vale {@link #predeterminados()}.
 * <p>
 * El Administrador tiene siempre todos. Los permisos no editables
 * ({@link #isEditable()}) son solo del Administrador.
 * <p>
 * Los predeterminados son la matriz aprobada en la fase 5 de seguridad.
 * <b>Al agregar un permiso, ponerlo al final de su módulo; no renombrar los
 * existentes</b> (el nombre se guarda en la base).
 */
public enum Permiso {

    // ---------------------------------------------------------------- Venta / POS
    VENTA_POS(ModuloSistema.VENTA, "Vender en el punto de venta", Tipo.ACCION, SUPERVISOR, CAJERO),
    VENTA_MOVIMIENTO_CAJA(ModuloSistema.VENTA, "Movimientos de caja (tarjeta, fondo extra)", Tipo.ACCION,
            SUPERVISOR, CAJERO),
    VENTA_ANULAR(ModuloSistema.VENTA, "Anular factura", Tipo.ACCION, SUPERVISOR),
    VENTA_DEVOLUCION(ModuloSistema.VENTA, "Devolución de venta", Tipo.ACCION, SUPERVISOR),
    VENTA_CERRAR_CAJA(ModuloSistema.VENTA, "Cerrar caja", Tipo.ACCION, SUPERVISOR),
    VENTA_CAJA_DIARIA(ModuloSistema.VENTA, "Ver la caja diaria", Tipo.VER, SUPERVISOR),
    VENTA_FIAR_SOBRE_LIMITE(ModuloSistema.VENTA, "Fiar por encima del límite de crédito", Tipo.ACCION, SUPERVISOR),
    VENTA_CLIENTE_RAPIDO(ModuloSistema.VENTA, "Crear clientes desde el fiado del POS", Tipo.ACCION,
            SUPERVISOR, CAJERO),
    VENTA_CAJAS(ModuloSistema.VENTA, "Configurar las cajas (crear, renombrar, desactivar)", Tipo.ACCION,
            SUPERVISOR),

    // ---------------------------------------------------------------- Clientes
    CLIENTE_VER(ModuloSistema.CLIENTES, "Ver clientes", Tipo.VER, SUPERVISOR, CAJERO),
    CLIENTE_EDITAR(ModuloSistema.CLIENTES, "Crear o editar clientes y su límite de crédito", Tipo.ACCION,
            SUPERVISOR),

    // ---------------------------------------------------------------- CxC
    CXC_VER(ModuloSistema.CXC, "Ver facturas, recibos y estado de cuenta", Tipo.VER, SUPERVISOR, CAJERO),
    CXC_COBRAR(ModuloSistema.CXC, "Cobrar y abonar", Tipo.ACCION, SUPERVISOR, CAJERO),
    CXC_ANULAR_RECIBO(ModuloSistema.CXC, "Anular recibos de ingreso", Tipo.ACCION, SUPERVISOR),
    CXC_AJUSTE(ModuloSistema.CXC, "Ajustar la cuenta de un cliente", Tipo.ACCION, SUPERVISOR),

    // ---------------------------------------------------------------- CxP
    CXP_VER(ModuloSistema.CXP, "Ver facturas de compra y recibos de egreso", Tipo.VER, SUPERVISOR),
    CXP_PAGAR(ModuloSistema.CXP, "Pagar a proveedores", Tipo.ACCION, SUPERVISOR),
    CXP_ANULAR(ModuloSistema.CXP, "Anular facturas de compra y recibos de egreso", Tipo.ACCION, SUPERVISOR),
    CXP_REGISTRAR_FACTURA(ModuloSistema.CXP, "Registrar facturas de compra", Tipo.ACCION, SUPERVISOR),

    // ---------------------------------------------------------------- Compras
    COMPRA_ORDENES(ModuloSistema.COMPRAS, "Crear y anular órdenes de compra", Tipo.ACCION, SUPERVISOR),
    COMPRA_RECEPCION(ModuloSistema.COMPRAS, "Recibir mercancía", Tipo.ACCION, SUPERVISOR),
    COMPRA_ANULAR_RECEPCION(ModuloSistema.COMPRAS, "Anular recepciones", Tipo.ACCION, SUPERVISOR),
    COMPRA_DEVOLUCION(ModuloSistema.COMPRAS, "Devoluciones a proveedor", Tipo.ACCION, SUPERVISOR),
    COMPRA_PROVEEDORES(ModuloSistema.COMPRAS, "Crear y editar proveedores", Tipo.ACCION, SUPERVISOR),
    COMPRA_CONSULTAR(ModuloSistema.COMPRAS, "Consultar órdenes, recepciones, devoluciones y proveedores",
            Tipo.VER, SUPERVISOR),

    // ---------------------------------------------------------------- Inventario
    INV_ARTICULOS_VER(ModuloSistema.INVENTARIO, "Ver artículos y existencias", Tipo.VER, SUPERVISOR),
    INV_ARTICULOS_EDITAR(ModuloSistema.INVENTARIO, "Crear o editar artículos y precios", Tipo.ACCION, SUPERVISOR),
    INV_AJUSTES(ModuloSistema.INVENTARIO, "Ajustes de inventario", Tipo.ACCION, SUPERVISOR),
    INV_MERMAS(ModuloSistema.INVENTARIO, "Mermas", Tipo.ACCION, SUPERVISOR),
    INV_ENTRADAS_SALIDAS(ModuloSistema.INVENTARIO, "Entradas y salidas manuales", Tipo.ACCION, SUPERVISOR),
    INV_TRASLADOS(ModuloSistema.INVENTARIO, "Traslados entre almacenes", Tipo.ACCION, SUPERVISOR),
    INV_CONTEO(ModuloSistema.INVENTARIO, "Conteo cíclico", Tipo.ACCION, SUPERVISOR),
    INV_LOTES(ModuloSistema.INVENTARIO, "Lotes y vencimientos", Tipo.ACCION, SUPERVISOR),
    INV_ENVASES(ModuloSistema.INVENTARIO, "Envases retornables", Tipo.ACCION, SUPERVISOR),
    INV_ANALISIS(ModuloSistema.INVENTARIO, "Análisis (ABC, merma, historial de precios)", Tipo.VER, SUPERVISOR),
    INV_CONSULTAR_MOVIMIENTOS(ModuloSistema.INVENTARIO,
            "Consultar ajustes, mermas, entradas, salidas, traslados, conteos, lotes y envases", Tipo.VER,
            SUPERVISOR),

    // ---------------------------------------------------------------- Delivery
    DELIVERY_MONITOR(ModuloSistema.DELIVERY, "Monitor y consulta de deliveries", Tipo.VER, SUPERVISOR, CAJERO),
    DELIVERY_LIQUIDAR(ModuloSistema.DELIVERY, "Liquidar delivery", Tipo.ACCION, SUPERVISOR),
    DELIVERY_ANULAR_LIQUIDACION(ModuloSistema.DELIVERY, "Anular liquidaciones", Tipo.ACCION, SUPERVISOR),
    DELIVERY_ABONO_MOTORISTA(ModuloSistema.DELIVERY, "Abonos de motorista", Tipo.ACCION, SUPERVISOR),
    DELIVERY_CATALOGOS(ModuloSistema.DELIVERY, "Crear y editar motoristas y vehículos", Tipo.ACCION, SUPERVISOR),
    DELIVERY_CAMBIAR_ESTADO(ModuloSistema.DELIVERY, "Cambiar el estado de un delivery", Tipo.ACCION, SUPERVISOR,
            CAJERO),
    DELIVERY_CONSULTAR(ModuloSistema.DELIVERY, "Consultar liquidaciones, cuentas de motoristas y vehículos",
            Tipo.VER, SUPERVISOR),

    // ---------------------------------------------------------------- Seguridad (solo Administrador)
    SEGURIDAD_USUARIOS(ModuloSistema.SEGURIDAD, "Usuarios, permisos y bitácora de acceso", Tipo.VER),
    SEGURIDAD_BITACORA(ModuloSistema.SEGURIDAD, "Ver la bitácora de acceso", Tipo.VER, AUDITOR),
    SEGURIDAD_CONFIGURACION(ModuloSistema.SEGURIDAD, "Configuración general del sistema", Tipo.VER);

    /** Abre una pantalla o deja hacer una acción. */
    public enum Tipo {
        VER, ACCION
    }

    private final ModuloSistema modulo;
    private final String descripcion;
    private final Tipo tipo;
    private final EnumSet<RolUsuario> predeterminados;

    Permiso(ModuloSistema modulo, String descripcion, Tipo tipo, RolUsuario... roles) {
        this.modulo = modulo;
        this.descripcion = descripcion;
        this.tipo = tipo;
        this.predeterminados = roles.length == 0 ? EnumSet.noneOf(RolUsuario.class)
                : EnumSet.copyOf(Arrays.asList(roles));
        // El Auditor ve por defecto todas las pantallas (menos Seguridad); nunca tiene acciones
        if (tipo == Tipo.VER && modulo != ModuloSistema.SEGURIDAD) {
            this.predeterminados.add(RolUsuario.AUDITOR);
        }
    }

    public ModuloSistema getModulo() {
        return modulo;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public Tipo getTipo() {
        return tipo;
    }

    /** Roles (además del Administrador) que lo tienen si nadie lo cambió. */
    public Set<RolUsuario> predeterminados() {
        return EnumSet.copyOf(predeterminados);
    }

    /**
     * Si el administrador lo puede asignar a otros roles. Los de Seguridad no,
     * salvo ver la bitácora (que es solo mirar).
     */
    public boolean isEditable() {
        return modulo != ModuloSistema.SEGURIDAD || this == SEGURIDAD_BITACORA;
    }

    /** Los permisos de un módulo, en el orden del catálogo. */
    public static List<Permiso> delModulo(ModuloSistema modulo) {
        return Arrays.stream(values()).filter(p -> p.modulo == modulo).toList();
    }
}
