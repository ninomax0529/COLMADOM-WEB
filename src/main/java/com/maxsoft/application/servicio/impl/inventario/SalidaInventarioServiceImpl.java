package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.util.CostoInventarioUtil;
import com.maxsoft.application.modelo.AjusteInventario;
import com.maxsoft.application.modelo.Almacen;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloAlmacen;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleAjusteInventario;
import com.maxsoft.application.modelo.DetalleFacturaDeVenta;
import com.maxsoft.application.modelo.DetalleMerma;
import com.maxsoft.application.modelo.DetalleSalidaInventario;
import com.maxsoft.application.modelo.DetalleTrasladoInventario;
import com.maxsoft.application.modelo.FacturaDeVenta;
import com.maxsoft.application.modelo.Merma;
import com.maxsoft.application.modelo.MovimientoInventario;
import com.maxsoft.application.modelo.RecepcionMercancia;
import com.maxsoft.application.modelo.DetalleRecepcionMercancia;
import com.maxsoft.application.modelo.SalidaInventario;
import com.maxsoft.application.modelo.TipoDocumento;
import com.maxsoft.application.modelo.TipoMovimiento;
import com.maxsoft.application.modelo.TrasladoInventario;
import com.maxsoft.application.modelo.Usuario;
import com.maxsoft.application.repo.ArticuloRepo;
import com.maxsoft.application.repo.SalidaInventarioRepo;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloAlmacenService;
import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.servicio.interfaces.inventario.MovimientoInventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.SalidaInventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.TipoDocumentoService;
import com.maxsoft.application.servicio.interfaces.inventario.TipoMovimientoService;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Date;
import java.util.List;
import java.util.Optional;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SalidaInventarioServiceImpl implements SalidaInventarioService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;
    private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(SalidaInventarioServiceImpl.class);


    private final SalidaInventarioRepo salidaRepo;
    private final ArticuloRepo articuloRepo;
    private final MovimientoInventarioService movimientoService;
    private final TipoDocumentoService tipoDocumentoService;
    private final TipoMovimientoService tipoMovimientoService;
    private final ArticuloAlmacenService articuloAlmacenService;
    private final ArticuloEmpaqueService articuloEmpaqueService;

    @Autowired
    private com.maxsoft.application.servicio.interfaces.inventario.LoteService loteService;

    @Autowired
    public SalidaInventarioServiceImpl(SalidaInventarioRepo salidaRepo,
            ArticuloRepo articuloRepo,
            MovimientoInventarioService movimientoService,
            TipoDocumentoService tipoDocumentoService,
            TipoMovimientoService tipoMovimientoService,
            ArticuloAlmacenService articuloAlmacenService,
            ArticuloEmpaqueService articuloEmpaqueService
    ) {
        this.salidaRepo = salidaRepo;
        this.articuloRepo = articuloRepo;
        this.movimientoService = movimientoService;
        this.tipoDocumentoService = tipoDocumentoService;
        this.tipoMovimientoService = tipoMovimientoService;
        this.articuloAlmacenService = articuloAlmacenService;
        this.articuloEmpaqueService = articuloEmpaqueService;

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario guardar(SalidaInventario obj, String usuario) {
        // Salida/entrada manual desde la pantalla: es de supervisor
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_ENTRADAS_SALIDAS);
        return guardarDocumento(obj, usuario);
    }

    /** Guarda el documento y mueve el kardex; lo usan también la venta, anulaciones y devoluciones. */
    private SalidaInventario guardarDocumento(SalidaInventario obj, String usuario) {

        // 1. Guardar la cabecera del documento de salida
        SalidaInventario salidaGuardada = salidaRepo.save(obj);

        // Número propio de la salida (como ENT-n en las entradas). Antes usaba el número del
        // documento origen y el traslado #1 y la factura #1 quedaban ambos como "SAL-1".
        String numDocumento = "SAL-" + (salidaGuardada.getCodigo() != null
                ? salidaGuardada.getCodigo()
                : System.currentTimeMillis());

        // Corregido: getTipoMovimiento (se eliminó la 'a' extra)
        TipoDocumento tp = this.tipoDocumentoService.getTipoDocumento(2);
        TipoMovimiento tm = this.tipoMovimientoService.getTipoMovimientoa(2);

        // 2. Procesar detalles para impacto en el Kardex
        Collection<DetalleSalidaInventario> detalles = salidaGuardada.getDetalleSalidaInventarioCollection();

        if (detalles != null && !detalles.isEmpty()) {

            for (DetalleSalidaInventario detalle : detalles) {

                detalle.setSalidaInventario(salidaGuardada);
                Articulo articuloProxy = detalle.getArticulo();

                if (articuloProxy != null && articuloProxy.getCodigo() != null) {

                    log.debug("Factor " + detalle.getFactorConversion());
                    log.debug("CantidaBase " + detalle.getCantidadFisicaBase());

                    Articulo articulo = articuloRepo.findById(articuloProxy.getCodigo())
                            .orElse(articuloProxy);

                    BigDecimal cantidadSalida = detalle.getCantidad() != null
                            ? detalle.getCantidad()
                            : BigDecimal.ZERO;

                    Almacen alm = detalle.getAlmacen() != null
                            ? detalle.getAlmacen()
                            : new Almacen(1);

                    if (cantidadSalida.compareTo(BigDecimal.ZERO) > 0) {

                        BigDecimal costoUnitario = detalle.getCostoUnitario() != null
                                ? detalle.getCostoUnitario()
                                : BigDecimal.ZERO;
                        BigDecimal subTotal = costoUnitario.multiply(cantidadSalida);
                        BigDecimal itbis = BigDecimal.ZERO;
                        BigDecimal total = subTotal.add(itbis);
                        BigDecimal factor = (detalle.getFactorConversion() != null && detalle.getFactorConversion().signum() > 0) ? detalle.getFactorConversion() : BigDecimal.ONE;
                        BigDecimal cantidadFisicaBase = factor.multiply(cantidadSalida); // UNIDAD BASE

                        ArticuloEmpaque artEmpaq = this.articuloEmpaqueService.getEmpaqueBase(articulo.getCodigo()).orElse(null);

                        // Lote: el indicado en la línea, o FEFO si es null (solo artículos con control de lote)
                        List<MovimientoInventario> movs = movimientoService.registrarMovimientoConLote(
                                articulo, alm, artEmpaq, BigDecimal.ONE, cantidadFisicaBase,
                                subTotal, itbis, total, tm, tp, numDocumento, cantidadSalida,
                                usuario != null ? usuario : "SISTEMA", obj.getObservacion(),
                                detalle.getLote());

                        detalle.setMovimientosGenerados(movs);
                        // Existencia real (unidad base) antes y después, según el kardex; no la
                        // proyectada en pantalla, que puede estar vieja o no sumar otras filas
                        detalle.setExistenciaAnterior(movs.get(0).getExistenciaAnterior());
                        detalle.setExistencia(movs.get(movs.size() - 1).getExistenciaNueva());
                        // Si salió de un solo lote queda en la línea; si se repartió, el detalle está en el kardex
                        if (detalle.getLote() == null && movs.size() == 1) {
                            detalle.setLote(movs.get(0).getLote());
                        }
                        // Venta: guardar de qué lotes salió cada línea (para anular/devolver al mismo lote)
                        if (detalle.getDetalleFacturaOrigen() != null) {
                            loteService.registrarConsumoVenta(detalle.getDetalleFacturaOrigen(), movs,
                                    detalle.getAutorizadoLoteVencidoPor());
                        }
                    }
                }
            }
        }

        return salidaGuardada;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario crearSalidaPorVenta(FacturaDeVenta factura, List<DetalleFacturaDeVenta> listaDEtFactura) {

        SalidaInventario salida = new SalidaInventario();
        Date fechaActual = new Date();

        salida.setFecha(factura.getFecha() != null ? factura.getFecha() : fechaActual);
        salida.setFechaRegistro(fechaActual);
        salida.setFechaContabilizacion(factura.getFecha() != null ? factura.getFecha() : fechaActual);

        salida.setTipoDocumento(this.tipoDocumentoService.getTipoDocumento(5)); // ID 5: Venta POS
        salida.setNumeroDocumento(factura.getCodigo() != null ? factura.getCodigo().toString() : "");
        salida.setUsuario(usuarioActual.entidad());
        salida.setNombreUsuario(usuarioActual.nombre(factura.getNombreUsuario()));
        salida.setAnulada(false);
        salida.setObservacion("Salida automática por Factura POS #" + factura.getCodigo());

        List<DetalleSalidaInventario> detalles = new ArrayList<>();

        if (!listaDEtFactura.isEmpty()) {

            log.debug("listaDEtFactura " + listaDEtFactura.size());

            for (DetalleFacturaDeVenta detFactura : listaDEtFactura) {

//                if (detFactura.getArticulo() != null && Boolean.TRUE.equals(detFactura.getArticulo().getInventariable())) {
                DetalleSalidaInventario detSalida = new DetalleSalidaInventario();

                detSalida.setSalidaInventario(salida);
                detSalida.setArticulo(detFactura.getArticulo());
                detSalida.setDescripcionArticulo(detFactura.getArticulo().getDescripcion());
                detSalida.setCantidad(detFactura.getCantidad());
                detSalida.setAlmacen(detFactura.getAlmacen());
                detSalida.setNombreAlmacen(detFactura.getNombreAlmacen());
                detSalida.setUnidad(detFactura.getUnidad());
                detSalida.setFactorConversion(detFactura.getFactorConversion());
                detSalida.setCantidadFisicaBase(detFactura.getCantidadFisicaBase());
                detSalida.setArticuloEmpaque(detFactura.getArticuloEmpaque());
                detSalida.setItbis(detFactura.getTotalItbis());
                detSalida.setSubTotal(detFactura.getSubTotal());
                detSalida.setTotal(detFactura.getTotal());

                BigDecimal stockActual = detFactura.getArticulo().getExistencia() != null
                        ? detFactura.getArticulo().getExistencia()
                        : BigDecimal.ZERO;

                detSalida.setExistenciaAnterior(stockActual);
                detSalida.setExistencia(stockActual);
//                    detSalida.setUnidad(detFactura.getArticulo().getUnidadSalida());
                detSalida.setCostoUnitario(detFactura.getPrecioCompra());

                detSalida.setPrecioCompra(detFactura.getPrecioCompra());
                detSalida.setPrecioVenta(detFactura.getPrecioVenta() != null ? detFactura.getPrecioVenta() : BigDecimal.ZERO);

                // Lotes: la venta sale por FEFO y se registra de qué lote salió cada línea
                detSalida.setDetalleFacturaOrigen(detFactura);
                detSalida.setAutorizadoLoteVencidoPor(factura.getAutorizadoLoteVencidoPor());

                detalles.add(detSalida);
//                }
            }

        } else {
            throw new IllegalArgumentException("Detalle de la factura vacio '");
        }

        salida.setDetalleSalidaInventarioCollection(detalles);

        return guardarDocumento(salida, salida.getNombreUsuario());
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario crearSalidaPorAjuste(AjusteInventario ajuste, List<DetalleAjusteInventario> detalles) {

        SalidaInventario salida = new SalidaInventario();

        salida.setFechaRegistro(new Date());
        salida.setFecha(ajuste.getFecha());
        salida.setTipoDocumento(this.tipoDocumentoService.getTipoDocumento(3)); // Asignar Tipo Ajuste
        salida.setNumeroDocumento(ajuste.getCodigo() != null ? ajuste.getCodigo().toString() : "");
        salida.setUsuario(ajuste.getUsuario() != null ? ajuste.getUsuario() : usuarioActual.entidad());

        String nombreUsuario = (ajuste.getUsuario() != null && ajuste.getUsuario().getNombre() != null)
                ? ajuste.getUsuario().getNombre() : "SISTEMA";

        salida.setNombreUsuario(nombreUsuario);
        salida.setObservacion("Salida por Ajuste de Inventario #" + ajuste.getCodigo() + ". "
                + (ajuste.getObservacion() != null ? ajuste.getObservacion() : ""));

        List<DetalleSalidaInventario> detallesSalida = new ArrayList<>();
        java.util.Map<DetalleAjusteInventario, DetalleSalidaInventario> porLinea = new java.util.IdentityHashMap<>();

        if (detalles != null) {

            for (DetalleAjusteInventario det : detalles) {

//                if (det.getArticulo() != null && det.getCantidad() != null && det.getCantidad().compareTo(BigDecimal.ZERO) > 0) {
                DetalleSalidaInventario detSalida = new DetalleSalidaInventario();

                detSalida.setSalidaInventario(salida);
                detSalida.setArticulo(det.getArticulo());
                detSalida.setDescripcionArticulo(det.getArticulo().getDescripcion());
                detSalida.setCantidad(det.getCantidad());
                detSalida.setAlmacen(det.getAlmacen());

                BigDecimal stockActual = det.getArticulo().getExistencia() != null
                        ? det.getArticulo().getExistencia()
                        : BigDecimal.ZERO;

                detSalida.setExistenciaAnterior(stockActual);
                detSalida.setExistencia(stockActual);
                detSalida.setUnidad(det.getArticuloEmpaque().getUnidadEmpaque());
                detSalida.setFactorConversion(det.getFactorConversion());
                detSalida.setCantidadFisicaBase(det.getFactorConversion().multiply(det.getCantidad()));
                detSalida.setArticuloEmpaque(det.getArticuloEmpaque());

                // Costo de la PRESENTACIÓN (guardar() lo multiplica por la cantidad en
                // presentación); antes iba el costo base y una caja quedaba como una unidad
                BigDecimal costo = CostoInventarioUtil.costoPresentacion(det.getCostoUnitario(),
                        det.getArticulo().getPrecioCompra(), det.getFactorConversion());
                BigDecimal precio = det.getArticulo().getPrecioVenta() != null ? det.getArticulo().getPrecioVenta() : BigDecimal.ZERO;

                detSalida.setCostoUnitario(costo);
                detSalida.setPrecioCompra(costo);
                detSalida.setPrecioVenta(precio);
                detSalida.setLote(det.getLote()); // ajuste negativo: lote elegido, o FEFO si es null

                detallesSalida.add(detSalida);
                porLinea.put(det, detSalida);
//                }
            }
        }

        salida.setDetalleSalidaInventarioCollection(detallesSalida);

        SalidaInventario guardada = guardarDocumento(salida, nombreUsuario);

        // Si salió de un solo lote (FEFO), el ajuste también lo guarda
        porLinea.forEach((det, detSalida) -> {
            if (det.getLote() == null && detSalida.getLote() != null) {
                det.setLote(detSalida.getLote());
                det.setNumeroLote(detSalida.getLote().getNumeroLote());
                det.setFechaVencimientoLote(detSalida.getLote().getFechaVencimiento());
            }
        });
        return guardada;
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalidaInventario> getLista() {
        return salidaRepo.findAll();
    }

    @Override
    @Transactional(readOnly = true)
    public List<DetalleSalidaInventario> getDetalle(int codigoSalida) {
        return salidaRepo.getDetalle(codigoSalida);
    }

    @Override
    @Transactional(readOnly = true)
    public List<SalidaInventario> getLista(boolean estado) {
        return salidaRepo.getLista(estado);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario crearSalidaPorTraslado(TrasladoInventario traslado, List<DetalleTrasladoInventario> detalles) {

        SalidaInventario salida = new SalidaInventario();

        salida.setFechaRegistro(new Date());
        salida.setFecha(traslado.getFechaEmision());
        salida.setTipoDocumento(this.tipoDocumentoService.getTipoDocumento(2));
        salida.setNumeroDocumento(traslado.getCodigo() != null ? traslado.getCodigo().toString() : "");
        salida.setUsuario(traslado.getUsuarioEnvia() != null ? traslado.getUsuarioEnvia() : usuarioActual.entidad());

        String nombreUsuario = (traslado.getUsuarioEnvia() != null && traslado.getUsuarioEnvia().getNombre() != null)
                ? traslado.getUsuarioEnvia().getNombre() : "SISTEMA";

        salida.setNombreUsuario(nombreUsuario);
        salida.setObservacion("Salida por Traslado de Inventario #" + traslado.getCodigo() + ". "
                + (traslado.getObservacion() != null ? traslado.getObservacion() : ""));

        Almacen almacenOrigen = traslado.getAlmacenOrigen();

        List<DetalleSalidaInventario> detallesSalida = new ArrayList<>();

        if (detalles != null) {

            for (DetalleTrasladoInventario det : detalles) {

//                if (det.getArticulo() != null && det.getCantidadEnviada() != null && det.getCantidadEnviada().compareTo(BigDecimal.ZERO) > 0) {
                DetalleSalidaInventario detSalida = new DetalleSalidaInventario();

                // 1. Obtener el factor de conversión con fallback seguro a BigDecimal.ONE
                BigDecimal factorConversion = BigDecimal.ONE;

                if (det.getArticuloEmpaque() != null && det.getArticuloEmpaque().getFactorConversion() != null) {
                    factorConversion = det.getArticuloEmpaque().getFactorConversion();
                } else if (det.getFactorConversion() != null && det.getFactorConversion().compareTo(BigDecimal.ZERO) > 0) {
                    factorConversion = det.getFactorConversion();
                }

// 2. Asignar explícitamente el factor al detalle de salida antes de operar
                detSalida.setFactorConversion(factorConversion);

// 3. Obtener la cantidad enviada de manera segura
                BigDecimal cantidad = det.getCantidadEnviada() != null
                        ? det.getCantidadEnviada()
                        : BigDecimal.ZERO;

                detSalida.setCantidad(cantidad);

// 4. Multiplicación segura evitando NullPointerException
                BigDecimal cantidadFisicaBase = cantidad.multiply(factorConversion);
                detSalida.setCantidadFisicaBase(cantidadFisicaBase);

                detSalida.setArticuloEmpaque(det.getArticuloEmpaque());

                detSalida.setSalidaInventario(salida);
                detSalida.setArticulo(det.getArticulo());
                detSalida.setDescripcionArticulo(det.getArticulo().getDescripcion());
                detSalida.setCantidad(det.getCantidadEnviada());

                // Protección Optional al buscar la existencia por almacén
                Optional<ArticuloAlmacen> optArtiAlm = (almacenOrigen != null && det.getArticulo().getCodigo() != null)
                        ? this.articuloAlmacenService.buscarPorArticuloYAlmacen(det.getArticulo().getCodigo(), almacenOrigen.getCodigo())
                        : Optional.empty();

                BigDecimal stockActual = BigDecimal.ZERO;
                if (optArtiAlm.isPresent()) {
                    detSalida.setAlmacen(optArtiAlm.get().getAlmacen());
                    stockActual = optArtiAlm.get().getExistencia() != null ? optArtiAlm.get().getExistencia() : BigDecimal.ZERO;
                } else {
                    detSalida.setAlmacen(almacenOrigen);
                }

                detSalida.setExistenciaAnterior(stockActual);
                detSalida.setExistencia(stockActual);
                detSalida.setUnidad(det.getUnidad());
                detSalida.setLote(det.getLote()); // traslado: lote elegido, o FEFO si es null

                // Costo de la PRESENTACIÓN (guardar() lo multiplica por la cantidad en
                // presentación); antes iba el costo base y una caja quedaba como una unidad
                BigDecimal costo = CostoInventarioUtil.costoPresentacion(det.getCostoUnitario(),
                        det.getArticulo().getPrecioCompra(), factorConversion);
                BigDecimal precio = det.getArticulo().getPrecioVenta() != null ? det.getArticulo().getPrecioVenta() : BigDecimal.ZERO;

                detSalida.setCostoUnitario(costo);
                detSalida.setPrecioCompra(costo);
                detSalida.setPrecioVenta(precio);

                BigDecimal cantidadFisicaBase1 = detSalida.getCantidad()
                        .multiply(detSalida.getFactorConversion());

                detSalida.setCantidadFisicaBase(cantidadFisicaBase1);

                detallesSalida.add(detSalida);
//                }
            }
        }

        salida.setDetalleSalidaInventarioCollection(detallesSalida);

        SalidaInventario guardada = guardarDocumento(salida, nombreUsuario);

        // La entrada al destino debe repetir los mismos lotes que salieron del origen
        if (detalles != null) {
            for (int i = 0; i < detalles.size() && i < detallesSalida.size(); i++) {
                detalles.get(i).setMovimientosSalida(detallesSalida.get(i).getMovimientosGenerados());
            }
        }
        return guardada;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario crearSalidaPorMerma(Merma merma, List<DetalleMerma> detalles) {

        SalidaInventario salida = new SalidaInventario();

        salida.setFechaRegistro(new Date());
        salida.setFecha(merma.getFecha());
        salida.setTipoDocumento(this.tipoDocumentoService.getTipoDocumento(2));
        salida.setNumeroDocumento(merma.getCodigo() != null ? merma.getCodigo().toString() : "");
        salida.setUsuario(merma.getUsuario());

        String nombreUsuario = (merma.getUsuario() != null && merma.getUsuario().getNombre() != null)
                ? merma.getUsuario().getNombre() : "SISTEMA";

        salida.setNombreUsuario(nombreUsuario);
        salida.setObservacion("Salida por Merma de Inventario #" + merma.getCodigo() + ". "
                + (merma.getObservacion() != null ? merma.getObservacion() : ""));

        List<DetalleSalidaInventario> detallesSalida = new ArrayList<>();

        if (detalles != null) {

            for (DetalleMerma det : detalles) {

//                if (det.getArticulo() != null && det.getCantidadEnviada() != null && det.getCantidadEnviada().compareTo(BigDecimal.ZERO) > 0) {
                DetalleSalidaInventario detSalida = new DetalleSalidaInventario();

                // 1. Obtener el factor de conversión con fallback seguro a BigDecimal.ONE
                BigDecimal factorConversion = BigDecimal.ONE;

                if (det.getArticuloEmpaque() != null && det.getArticuloEmpaque().getFactorConversion() != null) {
                    factorConversion = det.getArticuloEmpaque().getFactorConversion();
                } else if (det.getFactorConversion() != null && det.getFactorConversion().compareTo(BigDecimal.ZERO) > 0) {
                    factorConversion = det.getFactorConversion();
                }

// 2. Asignar explícitamente el factor al detalle de salida antes de operar
                detSalida.setFactorConversion(factorConversion);

// 3. Obtener la cantidad enviada de manera segura
                BigDecimal cantidad = det.getCantidad() != null
                        ? det.getCantidad()
                        : BigDecimal.ZERO;

                detSalida.setCantidad(cantidad);

// 4. Multiplicación segura evitando NullPointerException
                BigDecimal cantidadFisicaBase = cantidad.multiply(factorConversion);
                detSalida.setCantidadFisicaBase(cantidadFisicaBase);

                detSalida.setArticuloEmpaque(det.getArticuloEmpaque());

                detSalida.setSalidaInventario(salida);
                detSalida.setArticulo(det.getArticulo());
                detSalida.setDescripcionArticulo(det.getArticulo().getDescripcion());
                detSalida.setCantidad(det.getCantidad());

                detSalida.setLote(det.getLote()); // merma: lote elegido (p. ej. el vencido), o FEFO si es null

                // Protección Optional al buscar la existencia por almacén
                Optional<ArticuloAlmacen> optArtiAlm = (merma.getAlmacen() != null && det.getArticulo().getCodigo() != null)
                        ? this.articuloAlmacenService.buscarPorArticuloYAlmacen(det.getArticulo().getCodigo(), merma.getAlmacen().getCodigo())
                        : Optional.empty();
                BigDecimal stockActual = BigDecimal.ZERO;
//                    
                if (optArtiAlm.isPresent()) {

                    detSalida.setAlmacen(optArtiAlm.get().getAlmacen());
                    stockActual = optArtiAlm.get().getExistencia() != null ? optArtiAlm.get().getExistencia() : BigDecimal.ZERO;
                } else {
                    detSalida.setAlmacen(merma.getAlmacen());
                }

                detSalida.setExistenciaAnterior(stockActual);
                detSalida.setExistencia(stockActual);
                detSalida.setUnidad(det.getArticuloEmpaque().getUnidadEmpaque());

                // Costo de la PRESENTACIÓN: guardar() lo multiplica por la cantidad en
                // presentación. Se usa el de la línea de merma (costo del empaque, o
                // costo base x factor); antes iba el costo base y una caja de 24 quedaba
                // en el kardex por el valor de una unidad.
                BigDecimal costo = CostoInventarioUtil.costoPresentacion(det.getCostoUnitario(),
                        det.getArticulo().getPrecioCompra(), factorConversion);
                BigDecimal precio = det.getArticulo().getPrecioVenta() != null ? det.getArticulo().getPrecioVenta() : BigDecimal.ZERO;

                detSalida.setCostoUnitario(costo);
                detSalida.setPrecioCompra(costo);
                detSalida.setPrecioVenta(precio);

                detallesSalida.add(detSalida);
//                }
            }
        }

        salida.setDetalleSalidaInventarioCollection(detallesSalida);

        return guardarDocumento(salida, nombreUsuario);

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario crearSalidaPorAnulacionRecepcion(RecepcionMercancia recepcion,
            List<DetalleRecepcionMercancia> detalles, String usuario, String motivo) {

        Date ahora = new Date();
        String nombreUsuario = usuario != null && !usuario.isBlank() ? usuario : "SISTEMA";

        SalidaInventario salida = new SalidaInventario();
        salida.setFecha(ahora);
        salida.setFechaRegistro(ahora);
        salida.setFechaContabilizacion(ahora);
        salida.setTipoDocumento(this.tipoDocumentoService.getTipoDocumento(9)); // Recepción de mercancía
        salida.setNumeroDocumento("ANU-REC-" + recepcion.getCodigo());
        salida.setUsuario(usuarioActual.entidad());
        salida.setNombreUsuario(nombreUsuario);
        salida.setAnulada(false);
        salida.setObservacion("Salida por anulación de Recepción de Mercancía #" + recepcion.getCodigo()
                + (motivo != null && !motivo.isBlank() ? ". Motivo: " + motivo.trim() : ""));

        List<DetalleSalidaInventario> detallesSalida = new ArrayList<>();

        for (DetalleRecepcionMercancia det : detalles) {

            if (det.getArticulo() == null || det.getCantidadRecibida() == null
                    || det.getCantidadRecibida().signum() <= 0) {
                continue;
            }

            BigDecimal factor = det.getFactorConversion() != null && det.getFactorConversion().signum() > 0
                    ? det.getFactorConversion() : BigDecimal.ONE;
            Almacen almacen = det.getAlmacen() != null ? det.getAlmacen() : recepcion.getAlmacen();

            BigDecimal stockActual = (almacen != null)
                    ? this.articuloAlmacenService.buscarPorArticuloYAlmacen(det.getArticulo().getCodigo(), almacen.getCodigo())
                            .map(ArticuloAlmacen::getExistencia).orElse(BigDecimal.ZERO)
                    : BigDecimal.ZERO;

            DetalleSalidaInventario detSalida = new DetalleSalidaInventario();
            detSalida.setSalidaInventario(salida);
            detSalida.setArticulo(det.getArticulo());
            detSalida.setArticuloEmpaque(det.getArticuloEmpaque());
            detSalida.setDescripcionArticulo(det.getArticulo().getDescripcion());
            detSalida.setAlmacen(almacen);
            detSalida.setCantidad(det.getCantidadRecibida());
            detSalida.setFactorConversion(factor);
            detSalida.setCantidadFisicaBase(det.getCantidadRecibida().multiply(factor));
            detSalida.setExistenciaAnterior(stockActual);
            detSalida.setExistencia(stockActual);
            if (det.getArticuloEmpaque() != null) {
                detSalida.setUnidad(det.getArticuloEmpaque().getUnidadEmpaque());
            }
            // Se valora al mismo precio con que entró
            BigDecimal costo = det.getPrecioUnitario() != null ? det.getPrecioUnitario() : BigDecimal.ZERO;
            detSalida.setCostoUnitario(costo);
            detSalida.setPrecioCompra(costo);
            detSalida.setPrecioVenta(BigDecimal.ZERO);
            // Sale del mismo lote al que entró; si ya se vendió y no alcanza, la anulación se bloquea
            detSalida.setLote(det.getLote());

            detallesSalida.add(detSalida);
        }

        salida.setDetalleSalidaInventarioCollection(detallesSalida);
        return guardarDocumento(salida, nombreUsuario);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public SalidaInventario crearSalidaPorDevolucionProveedor(com.maxsoft.application.modelo.DevolucionProveedor devolucion,
            List<com.maxsoft.application.modelo.DetalleDevolucionProveedor> detalles, boolean desdeLoteNuevo,
            String usuario) {

        String nombreUsuario = usuario != null && !usuario.isBlank() ? usuario : "SISTEMA";
        Date ahora = new Date();

        SalidaInventario salida = new SalidaInventario();
        salida.setFecha(ahora);
        salida.setFechaRegistro(ahora);
        salida.setFechaContabilizacion(ahora);
        salida.setTipoDocumento(this.tipoDocumentoService.getTipoDocumento(10)); // Devolución a proveedor
        salida.setNumeroDocumento((desdeLoteNuevo ? "ANU-" : "") + devolucion.getNumero());
        salida.setUsuario(usuarioActual.entidad());
        salida.setNombreUsuario(nombreUsuario);
        salida.setAnulada(false);
        salida.setObservacion(desdeLoteNuevo
                ? "Retiro de la reposición por anulación de la devolución " + devolucion.getNumero()
                : "Devolución a proveedor " + devolucion.getNumero() + " ("
                + (devolucion.getProveedor() != null ? devolucion.getProveedor().getNombre() : "") + ")");

        Almacen almacen = devolucion.getAlmacen();
        List<DetalleSalidaInventario> lineas = new ArrayList<>();
        for (com.maxsoft.application.modelo.DetalleDevolucionProveedor det : detalles) {
            if (det.getCantidadBase().signum() <= 0) {
                continue;
            }
            BigDecimal stock = this.articuloAlmacenService
                    .buscarPorArticuloYAlmacen(det.getArticulo().getCodigo(), almacen.getCodigo())
                    .map(ArticuloAlmacen::getExistencia).orElse(BigDecimal.ZERO);

            DetalleSalidaInventario d = new DetalleSalidaInventario();
            d.setSalidaInventario(salida);
            d.setArticulo(det.getArticulo());
            d.setArticuloEmpaque(det.getArticuloEmpaque());
            d.setDescripcionArticulo(det.getArticulo().getDescripcion());
            d.setAlmacen(almacen);
            d.setCantidad(det.getCantidad());
            d.setFactorConversion(det.getFactorConversion());
            d.setCantidadFisicaBase(det.getCantidadBase());
            d.setExistenciaAnterior(stock);
            d.setExistencia(stock);
            d.setUnidad(det.getArticuloEmpaque().getUnidadEmpaque());
            d.setCostoUnitario(det.getCostoUnitario());
            d.setPrecioCompra(det.getCostoUnitario());
            d.setPrecioVenta(BigDecimal.ZERO);
            // Sale del lote exacto (si no alcanza, error); sin lote = FEFO
            d.setLote(desdeLoteNuevo ? det.getLoteNuevo() : det.getLote());
            lineas.add(d);
        }
        salida.setDetalleSalidaInventarioCollection(lineas);
        return guardarDocumento(salida, nombreUsuario);
    }
}