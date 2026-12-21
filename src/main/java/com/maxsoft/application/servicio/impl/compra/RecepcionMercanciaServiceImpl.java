/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.EntradaInventario;
import com.maxsoft.application.modelo.FacturaDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.ReciboDeEgreso;
import com.maxsoft.application.modelo.ReciboDeIngreso;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.EstadoDocumento;
import com.maxsoft.application.repo.ArticuloEmpaqueRepo;
import com.maxsoft.application.repo.ArticuloRepo;
import com.maxsoft.application.servicio.interfaces.inventario.SalidaInventarioService;
import java.math.RoundingMode;
import java.util.LinkedHashMap;
import java.util.Map;
import com.maxsoft.application.repo.RecepcionMercanciaRepo;
import com.maxsoft.application.servicio.interfaces.compra.RecepcionMercanciaService;
import com.maxsoft.application.servicio.interfaces.cxp.FacturaDeCompraService;
import com.maxsoft.application.servicio.interfaces.cxp.ReciboDeEgresoService;
import com.maxsoft.application.servicio.interfaces.inventario.EntradaDeInventarioService;
import java.math.BigDecimal;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class RecepcionMercanciaServiceImpl implements RecepcionMercanciaService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(RecepcionMercanciaServiceImpl.class);


    private final RecepcionMercanciaRepo recepcionRepo;
    private EntradaDeInventarioService entradaInventarioService;
    FacturaDeCompraService facturaDeCompraService;
    ReciboDeEgresoService reciboDeEgresoService;

    @org.springframework.beans.factory.annotation.Autowired
    private ArticuloEmpaqueRepo articuloEmpaqueRepo;

    @org.springframework.beans.factory.annotation.Autowired
    private ArticuloRepo articuloRepo;

    /**
     * La orden se actualiza directo en el repositorio: recibir o anular una
     * recepción no debe exigir además el permiso de crear/anular órdenes.
     */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.repo.OrdenDeCompraRepo ordenRepo;

    static final int CONDICION_CONTADO = 1;
    static final int SUPLIDOR_INFORMAL = 2;

    @org.springframework.beans.factory.annotation.Autowired
    private SalidaInventarioService salidaInventarioService;

    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.servicio.interfaces.inventario.EnvaseService envaseService;

    public RecepcionMercanciaServiceImpl(RecepcionMercanciaRepo recepcionRepo,
            EntradaDeInventarioService entradaInventarioService,
            FacturaDeCompraService facturaDeCompraService,
            ReciboDeEgresoService reciboDeEgresoService
    ) {
        this.recepcionRepo = recepcionRepo;
        this.entradaInventarioService = entradaInventarioService;
        this.facturaDeCompraService = facturaDeCompraService;
        this.reciboDeEgresoService=reciboDeEgresoService;

    }

    // =====================================================================
    // ANULACIÓN
    // =====================================================================
    private static final int ESTADO_DOCUMENTO_ANULADO = 4;

    /**
     * Reversa todo lo que hizo procesarRecepcion, en orden inverso:
     * 1) anula los recibos de egreso de su factura (si era de contado, el
     *    efectivo vuelve a la caja), 2) anula la factura de compra, 3) revierte
     *    el costo promedio, 4) saca la mercancía del inventario, 5) devuelve
     *    lo recibido a la orden de compra y 6) marca la recepción como anulada.
     * Si algo falla (p. ej. ya se vendió parte de la mercancía), no se cambia nada.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public RecepcionMercancia anularRecepcion(Integer codigo, String motivo, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.COMPRA_ANULAR_RECEPCION);

        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Indique el motivo de la anulación.");
        }
        String nombreUsuario = usuarioActual.nombre(usuario);

        RecepcionMercancia rec = recepcionRepo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La recepción #" + codigo + " no existe."));
        if (rec.getEstadoDocumento() != null
                && (Integer.valueOf(ESTADO_DOCUMENTO_ANULADO).equals(rec.getEstadoDocumento().getCodigo())
                || (rec.getEstadoDocumento().getNombre() != null
                && rec.getEstadoDocumento().getNombre().toLowerCase().contains("anul")))) {
            throw new IllegalStateException("La recepción #" + codigo + " ya está anulada.");
        }

        List<DetalleRecepcionMercancia> detalle = recepcionRepo.getDetalle(codigo);

        // 1 y 2. Pagos y factura de compra
        for (FacturaDeCompra fact : facturaDeCompraService.getFacturasDeRecepcion(codigo)) {
            if (Boolean.TRUE.equals(fact.getAnulada())) {
                continue;
            }
            for (ReciboDeEgreso recibo : reciboDeEgresoService.getRecibosVigentesDeFactura(fact.getCodigo())) {
                if (reciboDeEgresoService.pagaOtrasFacturas(recibo.getCodigo(), fact.getCodigo())) {
                    throw new IllegalStateException("El recibo de egreso #" + recibo.getCodigo()
                            + " también paga otras facturas. Anúlelo manualmente antes de anular la recepción.");
                }
                reciboDeEgresoService.anularReciboDeEgreso(recibo.getCodigo(),
                        "Anulación de recepción #" + codigo + ": " + motivo, nombreUsuario);
            }
            facturaDeCompraService.anularFactura(fact.getCodigo(), "Anulación de recepción #" + codigo + ": " + motivo);
        }

        // 3. Costo promedio (antes de sacar el stock: la fórmula usa la existencia actual)
        revertirCostoPromedio(detalle);

        // 4. Inventario
        salidaInventarioService.crearSalidaPorAnulacionRecepcion(rec, detalle, nombreUsuario, motivo);

        // 5. Orden de compra
        revertirOrdenDeCompra(rec, detalle);

        // Vacíos que se llevó el camión: vuelven a la existencia de envases
        envaseService.revertirVaciosDeRecepcion(codigo, nombreUsuario);

        // 6. Recepción
        rec.setEstadoDocumento(new EstadoDocumento(ESTADO_DOCUMENTO_ANULADO));
        rec.setNombreEstado("Anulada");
        String nota = "ANULADA por " + nombreUsuario + ": " + motivo.trim();
        String comentario = rec.getComentario() != null ? rec.getComentario() + " | " + nota : nota;
        rec.setComentario(comentario.length() > 250 ? comentario.substring(0, 250) : comentario);
        return recepcionRepo.save(rec);
    }

    /**
     * Inverso del costo promedio de la compra:
     * costo anterior = (existencia × costo actual − costo de la compra) / (existencia − cantidad comprada).
     * Si sin esta compra no queda existencia, el costo se deja como está.
     */
    private void revertirCostoPromedio(List<DetalleRecepcionMercancia> detalles) {

        Map<Integer, BigDecimal[]> compraPorArticulo = new LinkedHashMap<>();
        for (DetalleRecepcionMercancia det : detalles) {
            if (det.getArticulo() == null || det.getPrecioUnitario() == null
                    || det.getCantidadRecibida() == null || det.getCantidadRecibida().signum() <= 0) {
                continue;
            }
            BigDecimal factor = det.getFactorConversion() != null && det.getFactorConversion().signum() > 0
                    ? det.getFactorConversion() : BigDecimal.ONE;
            compraPorArticulo.merge(det.getArticulo().getCodigo(),
                    new BigDecimal[]{det.getCantidadRecibida().multiply(factor),
                        det.getCantidadRecibida().multiply(det.getPrecioUnitario())},
                    (a, b) -> new BigDecimal[]{a[0].add(b[0]), a[1].add(b[1])});
        }

        for (Map.Entry<Integer, BigDecimal[]> e : compraPorArticulo.entrySet()) {
            Articulo articulo = articuloRepo.findById(e.getKey()).orElse(null);
            if (articulo == null || articulo.getPrecioCompra() == null || articulo.getExistencia() == null) {
                continue;
            }
            BigDecimal cantidad = e.getValue()[0];
            BigDecimal costoCompra = e.getValue()[1];
            BigDecimal existenciaSinCompra = articulo.getExistencia().subtract(cantidad);
            if (existenciaSinCompra.signum() <= 0) {
                continue;
            }
            BigDecimal costoAnterior = articulo.getExistencia().multiply(articulo.getPrecioCompra())
                    .subtract(costoCompra)
                    .divide(existenciaSinCompra, 4, RoundingMode.HALF_UP);
            if (costoAnterior.signum() <= 0) {
                continue;
            }
            articulo.setPrecioCompra(costoAnterior.setScale(2, RoundingMode.HALF_UP));
            articuloRepo.save(articulo);

            for (ArticuloEmpaque emp : articuloEmpaqueRepo.findByArticuloCodigo(articulo.getCodigo())) {
                BigDecimal factor = emp.getFactorConversion() != null && emp.getFactorConversion().signum() > 0
                        ? emp.getFactorConversion() : BigDecimal.ONE;
                emp.setPrecioCompra(costoAnterior.multiply(factor).setScale(2, RoundingMode.HALF_UP));
                articuloEmpaqueRepo.save(emp);
            }
        }
    }

    /** Devuelve a la orden de compra lo que esta recepción había recibido. */
    private void revertirOrdenDeCompra(RecepcionMercancia rec, List<DetalleRecepcionMercancia> detalles) {

        if (rec.getOrdenCompra() == null) {
            return;
        }
        OrdenDeCompra orden = ordenRepo.bloquear(rec.getOrdenCompra().getCodigo()).orElse(null);
        if (orden == null || orden.getDetalleOrdendeDeCompraCollection() == null) {
            return;
        }

        for (DetalleRecepcionMercancia det : detalles) {
            DetalleOrdendeDeCompra linea = buscarLineaOrden(orden, det);
            BigDecimal recibida = det.getCantidadRecibida() != null ? det.getCantidadRecibida() : BigDecimal.ZERO;
            BigDecimal recibidaAntes = linea.getCantidadRecibida() != null ? linea.getCantidadRecibida() : BigDecimal.ZERO;
            BigDecimal pendiente = linea.getPendiente() != null ? linea.getPendiente() : BigDecimal.ZERO;

            linea.setCantidadRecibida(recibidaAntes.subtract(recibida).max(BigDecimal.ZERO));
            BigDecimal nuevoPendiente = pendiente.add(recibida);
            if (linea.getCantidad() != null) {
                nuevoPendiente = nuevoPendiente.min(linea.getCantidad());
            }
            linea.setPendiente(nuevoPendiente);
        }

        if (!"ANULADA".equalsIgnoreCase(orden.getEstado())) {
            boolean nadaRecibido = orden.getDetalleOrdendeDeCompraCollection().stream()
                    .allMatch(l -> l.getCantidadRecibida() == null || l.getCantidadRecibida().signum() <= 0);
            orden.setEstado(nadaRecibido ? "PENDIENTE" : "PARCIAL");
            orden.setCompletada("NO");
        }
        ordenRepo.save(orden);
    }

    @Override
    @Transactional(readOnly = true)
    public List<String> empaquesVendiendoConPerdida(java.util.Collection<Integer> articulos) {

        List<String> alertas = new java.util.ArrayList<>();
        if (articulos == null) {
            return alertas;
        }
        java.util.Set<Integer> codigos = new java.util.LinkedHashSet<>(articulos);
        codigos.remove(null);
        if (codigos.isEmpty()) {
            return alertas;
        }
        // Todos los empaques en una consulta; el aviso sale en el orden de la recepción
        Map<Integer, List<ArticuloEmpaque>> porArticulo = articuloEmpaqueRepo.findByArticuloCodigoIn(codigos)
                .stream().collect(java.util.stream.Collectors.groupingBy(e -> e.getArticulo().getCodigo()));
        for (Integer codigo : codigos) {
            for (ArticuloEmpaque emp : porArticulo.getOrDefault(codigo, List.of())) {
                boolean aLaVenta = !Boolean.FALSE.equals(emp.getSeVendeEn()) && !Boolean.FALSE.equals(emp.getEstado());
                BigDecimal costo = emp.getPrecioCompra();
                BigDecimal precio = emp.getPrecioVenta();
                if (!aLaVenta || costo == null || precio == null || precio.signum() <= 0) {
                    continue;
                }
                if (costo.compareTo(precio) >= 0) {
                    String articulo = emp.getArticulo() != null ? emp.getArticulo().getDescripcion() : emp.getNombreArticulo();
                    String empaque = emp.getDescripcionEmpaque() != null ? emp.getDescripcionEmpaque() : "";
                    alertas.add(articulo + (empaque.isBlank() ? "" : " (" + empaque + ")")
                            + ": costo RD$ " + String.format("%,.2f", costo)
                            + " ≥ precio de venta RD$ " + String.format("%,.2f", precio));
                }
            }
        }
        return alertas;
    }

    @Override
    @Transactional
    public RecepcionMercancia procesarRecepcion(RecepcionMercancia recepcion) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.COMPRA_RECEPCION);

        // Sin número de documento la recepción no se puede buscar ni cuadrar con el proveedor
        if (recepcion.getNumeroDocumento() == null || recepcion.getNumeroDocumento().isBlank()) {
            throw new IllegalArgumentException("Digite el número del conduce o NCF del proveedor.");
        }
        recepcion.setNumeroDocumento(recepcion.getNumeroDocumento().trim());
        validarDocumentoNoRecibido(recepcion);
        validarCondicionPago(recepcion);
        // La orden se bloquea aquí: si otro la anuló o la recibió mientras tanto, se avisa
        OrdenDeCompra orden = recepcion.getOrdenCompra() != null
                ? ordenVigente(recepcion.getOrdenCompra().getCodigo(), recepcion.getProveedor()) : null;

        // 1. Asignar la relación bidireccional en el detalle
        if (recepcion.getDetalleRecepcionMercanciaCollection() != null) {

            recepcion.getDetalleRecepcionMercanciaCollection().forEach(o -> {

                o.setCodigo(null); // Asegurar que sea una inserción nueva
                o.setRecepcionMercancia(recepcion);
                // El lote lo decide este proceso (número/vencimiento digitados o automático); un
                // lote que traiga la línea puede venir de un intento anterior revertido.
                o.setLote(null);
            });
        }

        FacturaDeCompra facturaDeCompra;
        ReciboDeEgreso reciboEgresa;
        // 2. Cambiar estado de la recepción a PROCESADO (si usas Enum o String)
//    recepcion.setEstado(EstadoDocumento.PROCESADO); // o recepcion.setEstado("PROCESADO");
        // 3. Guardar la Recepción de Mercancía
        RecepcionMercancia recepcionDB = recepcionRepo.save(recepcion);

        // Las mismas líneas recién guardadas (ya con su código): no hace falta volver a leerlas
        List<DetalleRecepcionMercancia> detalle = recepcionDB.getDetalleRecepcionMercanciaCollection() != null
                ? new java.util.ArrayList<>(recepcionDB.getDetalleRecepcionMercanciaCollection())
                : this.recepcionRepo.getDetalle(recepcionDB.getCodigo());

        if (esInformal(recepcionDB.getProveedor())) {

            facturaDeCompra = this.facturaDeCompraService.procesarFacturaInformal(recepcion, detalle);

        } else {

            facturaDeCompra = this.facturaDeCompraService.procesarFactura(recepcion, detalle);

        }

        if (facturaDeCompra.getCondicionPago().getCodigo() == 1) {//De contado

            log.debug("facturaDeCompra " + facturaDeCompra);
            reciboEgresa = this.reciboDeEgresoService.procesarReciboDeEgreso(facturaDeCompra);
        }

        EntradaInventario entradaInv = this.entradaInventarioService.crearEntradaPorRecepcion(recepcionDB, detalle);

        if (orden != null) {
            actualizarOrdenDeCompra(orden, recepcionDB);
        }

        // Vacíos (cascos, garrafones) que se lleva el camión del proveedor
        envaseService.entregarVaciosAProveedor(recepcionDB.getCodigo(), recepcion.getVaciosEntregados(),
                recepcionDB.getNombreProveedor(), recepcionDB.getNombreUsuario());

        return recepcionDB;
    }

    /** El mismo conduce/NCF del mismo proveedor no se recibe dos veces (inventario y deuda dobles). */
    private void validarDocumentoNoRecibido(RecepcionMercancia recepcion) {
        if (recepcion.getProveedor() == null || recepcion.getProveedor().getCodigo() == null) {
            return;
        }
        String previa = recepcionConDocumento(recepcion.getProveedor().getCodigo(), recepcion.getNumeroDocumento());
        if (previa != null) {
            throw new IllegalStateException(com.maxsoft.application.util.MensajeDetallado.de(
                    com.maxsoft.application.util.MensajeDetallado.DOCUMENTO_YA_RECIBIDO,
                    "Proveedor", recepcion.getProveedor().getNombre(),
                    "N° conduce / NCF", recepcion.getNumeroDocumento(),
                    "Recibido en", previa));
        }
    }

    @Override
    @Transactional(readOnly = true)
    public String recepcionConDocumento(Integer proveedor, String numeroDocumento) {
        if (proveedor == null || numeroDocumento == null || numeroDocumento.isBlank()) {
            return null;
        }
        List<RecepcionMercancia> previas = recepcionRepo.vigentesConDocumento(proveedor, numeroDocumento.trim(),
                ESTADO_DOCUMENTO_ANULADO);
        if (previas.isEmpty()) {
            return null;
        }
        RecepcionMercancia p = previas.get(0);
        String fecha = p.getFecha() != null ? new java.text.SimpleDateFormat("dd/MM/yyyy").format(p.getFecha()) : "";
        return "Recepción #" + p.getCodigo() + (fecha.isEmpty() ? "" : " del " + fecha);
    }

    static boolean esInformal(com.maxsoft.application.modelo.Proveedor p) {
        return p != null && p.getTipoSuplidor() != null
                && Integer.valueOf(SUPLIDOR_INFORMAL).equals(p.getTipoSuplidor().getCodigo());
    }

    /**
     * El proveedor informal no da factura con crédito: se le paga de contado al
     * recibir. Antes el crédito se cambiaba a contado sin avisar y el dinero salía de la caja.
     */
    static void validarCondicionPago(RecepcionMercancia rec) {
        if (rec.getCondicionPago() == null) {
            throw new IllegalArgumentException("Seleccione la condición de pago.");
        }
        if (esInformal(rec.getProveedor())
                && !Integer.valueOf(CONDICION_CONTADO).equals(rec.getCondicionPago().getCodigo())) {
            throw new IllegalArgumentException("A " + rec.getProveedor().getNombre()
                    + " (proveedor informal) se le paga de contado: cambie la condición de pago.");
        }
    }

    /** La orden de compra, bloqueada, si todavía se puede recibir y es del mismo proveedor. */
    private OrdenDeCompra ordenVigente(Integer codigo, com.maxsoft.application.modelo.Proveedor proveedor) {
        OrdenDeCompra orden = ordenRepo.bloquear(codigo)
                .orElseThrow(() -> new IllegalStateException("La orden de compra ya no existe."));
        String num = orden.getNumero() != null ? orden.getNumero() : "#" + codigo;
        if (Boolean.TRUE.equals(orden.getAnulada()) || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
            throw new IllegalStateException("La orden " + num + " fue anulada; ya no se puede recibir.");
        }
        if ("COMPLETADA".equalsIgnoreCase(orden.getEstado()) || "SI".equalsIgnoreCase(orden.getCompletada())) {
            throw new IllegalStateException("La orden " + num + " ya se recibió completa.");
        }
        if (orden.getDetalleOrdendeDeCompraCollection() == null || orden.getDetalleOrdendeDeCompraCollection().isEmpty()) {
            throw new IllegalStateException("La orden " + num + " no tiene detalle.");
        }
        if (proveedor != null && orden.getProveedor() != null
                && !mismoId(orden.getProveedor().getCodigo(), proveedor.getCodigo())) {
            throw new IllegalStateException("La orden " + num + " es de " + orden.getProveedor().getNombre()
                    + ", no de " + proveedor.getNombre() + ".");
        }
        return orden;
    }

    /** Suma lo recibido a cada línea de la orden y la deja PARCIAL o COMPLETADA. */
    private void actualizarOrdenDeCompra(OrdenDeCompra orden, RecepcionMercancia rec) {

        for (DetalleRecepcionMercancia det : rec.getDetalleRecepcionMercanciaCollection()) {

            DetalleOrdendeDeCompra linea = buscarLineaOrden(orden, det);

            BigDecimal recibida = det.getCantidadRecibida() != null ? det.getCantidadRecibida() : BigDecimal.ZERO;
            BigDecimal pendiente = linea.getPendiente() != null ? linea.getPendiente()
                    : linea.getCantidad() != null ? linea.getCantidad() : BigDecimal.ZERO;

            if (recibida.compareTo(pendiente) > 0) {
                throw new IllegalStateException("Se intenta recibir " + recibida.stripTrailingZeros().toPlainString()
                        + " de " + det.getDescripcionArticulo() + " y solo quedan "
                        + pendiente.stripTrailingZeros().toPlainString() + " pendientes en la orden.");
            }

            BigDecimal recibidaAntes = linea.getCantidadRecibida() != null ? linea.getCantidadRecibida() : BigDecimal.ZERO;
            linea.setCantidadRecibida(recibidaAntes.add(recibida));
            linea.setPendiente(pendiente.subtract(recibida));
        }

        // COMPLETADA si no queda nada pendiente en ninguna línea; si no, PARCIAL
        boolean completa = orden.getDetalleOrdendeDeCompraCollection().stream()
                .allMatch(l -> {
                    BigDecimal p = l.getPendiente() != null ? l.getPendiente() : l.getCantidad();
                    return p == null || p.compareTo(BigDecimal.ZERO) <= 0;
                });

        orden.setEstado(completa ? "COMPLETADA" : "PARCIAL");
        orden.setCompletada(completa ? "SI" : "NO");

        ordenRepo.save(orden);
    }

    private DetalleOrdendeDeCompra buscarLineaOrden(OrdenDeCompra orden, DetalleRecepcionMercancia det) {

        List<DetalleOrdendeDeCompra> delArticulo = orden.getDetalleOrdendeDeCompraCollection().stream()
                .filter(l -> l.getArticulo() != null && det.getArticulo() != null
                && mismoId(l.getArticulo().getCodigo(), det.getArticulo().getCodigo()))
                .toList();

        // 1) Mismo artículo + mismo empaque
        for (DetalleOrdendeDeCompra l : delArticulo) {

            if (l.getArticuloEmpaque() != null && det.getArticuloEmpaque() != null
                    && mismoId(l.getArticuloEmpaque().getCodigo(), det.getArticuloEmpaque().getCodigo())) {
                return l;
            }
        }

        // 2) Orden antigua: la línea no tiene empaque y es la única de ese artículo
        if (delArticulo.size() == 1 && delArticulo.get(0).getArticuloEmpaque() == null) {
            return delArticulo.get(0);
        }

        throw new IllegalStateException("No se encontró en la orden " + orden.getNumero()
                + " la línea del artículo " + det.getDescripcionArticulo()
                + (det.getArticuloEmpaque() != null ? " (empaque " + det.getArticuloEmpaque().getCodigo() + ")" : "") + ".");
    }

    private boolean mismoId(Object a, Object b) {
        return a != null && b != null && String.valueOf(a).equals(String.valueOf(b));
    }

    @Override
    public List<RecepcionMercancia> getLista() {
        return recepcionRepo.findAll();
    }

    @Override
    public List<RecepcionMercancia> getEntre(java.time.LocalDate desde, java.time.LocalDate hasta) {
        return recepcionRepo.entre(com.maxsoft.application.util.RangoFechas.inicio(desde),
                com.maxsoft.application.util.RangoFechas.finExclusivo(hasta));
    }

    @Override
    public List<DetalleRecepcionMercancia> getDetalle(int op) {
        return recepcionRepo.getDetalle(op);
    }

    @Override
    public List<RecepcionMercancia> recepcionesDesde(java.time.LocalDate desde) {
        java.util.Date inicio = java.util.Date.from(desde.atStartOfDay(java.time.ZoneId.systemDefault()).toInstant());
        return recepcionRepo.recepcionesDesde(inicio, ESTADO_DOCUMENTO_ANULADO);
    }

    @Override
    public List<DetalleRecepcionMercancia> detalleConEmpaque(Integer recepcion) {
        return recepcionRepo.detalleConEmpaque(recepcion);
    }

}
