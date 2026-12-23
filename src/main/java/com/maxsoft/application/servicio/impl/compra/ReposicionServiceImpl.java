package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.dto.ReposicionDTO;
import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.ArticuloProveedor;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.repo.ArticuloEmpaqueRepo;
import com.maxsoft.application.repo.ArticuloProveedorRepo;
import com.maxsoft.application.repo.ArticuloRepo;
import com.maxsoft.application.repo.OrdenDeCompraRepo;
import com.maxsoft.application.repo.ProveedorRepo;
import com.maxsoft.application.seguridad.Permisos;
import com.maxsoft.application.servicio.interfaces.compra.ReposicionService;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.util.CalculoFacturaUtil;
import com.maxsoft.application.util.CalculoOrdenCompraUtil;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Date;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReposicionServiceImpl implements ReposicionService {

    static final String COMENTARIO = "Generada por punto de reorden";
    static final String COMENTARIO_AUTOMATICA = "Generada automáticamente por punto de reorden (proceso nocturno)";

    private final OrdenDeCompraRepo ordenRepo;
    private final ArticuloRepo articuloRepo;
    private final ArticuloEmpaqueRepo empaqueRepo;
    private final ProveedorRepo proveedorRepo;
    private final ConfiguracionService configuracion;
    private final Permisos permisos;
    private final ArticuloProveedorRepo articuloProveedorRepo;

    public ReposicionServiceImpl(OrdenDeCompraRepo ordenRepo, ArticuloRepo articuloRepo,
            ArticuloEmpaqueRepo empaqueRepo, ProveedorRepo proveedorRepo, ConfiguracionService configuracion,
            Permisos permisos, ArticuloProveedorRepo articuloProveedorRepo) {
        this.articuloProveedorRepo = articuloProveedorRepo;
        this.ordenRepo = ordenRepo;
        this.articuloRepo = articuloRepo;
        this.empaqueRepo = empaqueRepo;
        this.proveedorRepo = proveedorRepo;
        this.configuracion = configuracion;
        this.permisos = permisos;
    }

    // =====================================================================
    // QUÉ HAY QUE REPONER
    // =====================================================================
    @Override
    @Transactional(readOnly = true)
    public List<ReposicionDTO> calcular() {
        List<Integer> conMinimo = ordenRepo.articulosConMinimo();
        if (conMinimo.isEmpty()) {
            return List.of();
        }
        Map<Integer, BigDecimal> transito = transito();

        // Los que están en el mínimo o por debajo (en unidades base)
        List<Articulo> faltan = new ArrayList<>();
        for (Articulo a : articuloRepo.findAllById(conMinimo)) {
            if (OrdenDeCompraServiceImpl.cantidadSugerida(a.getExistencia(), a.getMinimo(), a.getMaximo(),
                    transito.getOrDefault(a.getCodigo(), BigDecimal.ZERO), BigDecimal.ONE) != null) {
                faltan.add(a);
            }
        }
        if (faltan.isEmpty()) {
            return List.of();
        }
        Set<Integer> codigos = faltan.stream().map(Articulo::getCodigo).collect(Collectors.toSet());

        // Historial: el último suplidor de cada artículo y, por suplidor, la
        // última presentación y lo que costó la unidad base esa vez
        Map<Integer, Integer> ultimoSuplidor = new HashMap<>();
        Map<String, Integer> ultimaPresentacion = new HashMap<>();
        Map<String, BigDecimal> ultimoCostoUnidad = new HashMap<>();
        for (Object[] f : ordenRepo.comprasDe(codigos)) {
            int art = ((Number) f[0]).intValue();
            int prov = ((Number) f[1]).intValue();
            String clave = art + "/" + prov;
            ultimoSuplidor.putIfAbsent(art, prov);
            if (f[2] != null) {
                ultimaPresentacion.putIfAbsent(clave, ((Number) f[2]).intValue());
            }
            BigDecimal precio = f.length > 3 && f[3] != null ? new BigDecimal(f[3].toString()) : null;
            BigDecimal factor = f.length > 4 && f[4] != null ? new BigDecimal(f[4].toString()) : BigDecimal.ONE;
            if (precio != null && precio.signum() > 0 && !ultimoCostoUnidad.containsKey(clave)) {
                ultimoCostoUnidad.put(clave, precio.divide(factor.signum() > 0 ? factor : BigDecimal.ONE,
                        4, RoundingMode.HALF_UP));
            }
        }

        // La lista de suplidores de cada artículo (principal + alternos)
        Map<Integer, List<ArticuloProveedor>> listas = articuloProveedorRepo
                .findByArticuloInOrderByArticuloAscPrioridadAsc(codigos).stream()
                .collect(Collectors.groupingBy(ArticuloProveedor::getArticulo));

        Set<Integer> suplidores = new HashSet<>(ultimoSuplidor.values());
        faltan.stream().map(Articulo::getProveedorPrincipal).filter(Objects::nonNull).forEach(suplidores::add);
        listas.values().forEach(l -> l.forEach(ap -> suplidores.add(ap.getProveedor().getCodigo())));
        Map<Integer, Proveedor> proveedores = proveedorRepo.findAllById(suplidores).stream()
                .collect(Collectors.toMap(Proveedor::getCodigo, Function.identity()));
        Map<Integer, List<ArticuloEmpaque>> empaques = empaqueRepo.findByArticuloCodigoIn(codigos).stream()
                .collect(Collectors.groupingBy(e -> e.getArticulo().getCodigo()));
        int diasGenerales = configuracion.entero(Parametro.COMPRA_DIAS_ENTREGA);

        List<ReposicionDTO> lista = new ArrayList<>();
        for (Articulo a : faltan) {
            List<ArticuloEmpaque> delArticulo = empaques.getOrDefault(a.getCodigo(), List.of());
            BigDecimal enCamino = transito.getOrDefault(a.getCodigo(), BigDecimal.ZERO);

            // Las opciones: la lista del artículo en su orden; sin lista, el último que lo entregó
            List<ReposicionDTO.Opcion> opciones = new ArrayList<>();
            List<ArticuloProveedor> suya = listas.getOrDefault(a.getCodigo(), List.of());
            if (!suya.isEmpty()) {
                for (ArticuloProveedor ap : suya) {
                    Proveedor p = proveedores.get(ap.getProveedor().getCodigo());
                    if (p != null) {
                        opciones.add(opcion(a, p, ap.getPrioridad(), ap.getEmpaque(), ap.getCantidadMinima(),
                                ap.getDescuento(), ap.getCodigoEnProveedor(), delArticulo, enCamino,
                                ultimaPresentacion, ultimoCostoUnidad, diasGenerales));
                    }
                }
            } else {
                Integer ultimo = elegirSuplidor(a.getProveedorPrincipal(), ultimoSuplidor.get(a.getCodigo()));
                Proveedor p = ultimo != null ? proveedores.get(ultimo) : null;
                if (p != null) {
                    opciones.add(opcion(a, p, a.getProveedorPrincipal() != null ? 1 : 0, null, null, null, null,
                            delArticulo, enCamino, ultimaPresentacion, ultimoCostoUnidad, diasGenerales));
                }
            }

            ReposicionDTO.Opcion elegida = elegirOpcion(opciones);
            ReposicionDTO dto;
            if (elegida != null) {
                dto = new ReposicionDTO(a, elegida.empaque(), elegida.proveedor(), elegida.nombre(),
                        elegida.prioridad() == 1, cero(a.getExistencia()), cero(a.getMinimo()), cero(a.getMaximo()),
                        enCamino, elegida.cantidad(), elegida.costo(), opciones);
            } else {
                // Nadie a quien pedirle (o todos deshabilitados): se elige en la pantalla
                ArticuloEmpaque emp = OrdenDeCompraServiceImpl.presentacionDeCompra(delArticulo, null);
                BigDecimal factor = factor(emp);
                dto = new ReposicionDTO(a, emp, null, null, false, cero(a.getExistencia()), cero(a.getMinimo()),
                        cero(a.getMaximo()), enCamino, OrdenDeCompraServiceImpl.cantidadSugerida(a.getExistencia(),
                                a.getMinimo(), a.getMaximo(), enCamino, factor),
                        CalculoOrdenCompraUtil.costoActual(a, emp, factor), opciones);
            }
            lista.add(dto);
        }
        lista.sort(ORDEN);
        return lista;
    }

    /** Por suplidor (los sin suplidor al final) y, dentro, por artículo. */
    static final Comparator<ReposicionDTO> ORDEN = Comparator
            .comparing((ReposicionDTO r) -> r.nombreProveedor() == null)
            .thenComparing(r -> r.nombreProveedor() != null ? r.nombreProveedor() : "", String.CASE_INSENSITIVE_ORDER)
            .thenComparing(r -> r.articulo().getDescripcion() != null ? r.articulo().getDescripcion() : "",
                    String.CASE_INSENSITIVE_ORDER);

    /** El suplidor principal; si el artículo no tiene, el último que lo entregó o se le pidió. */
    static Integer elegirSuplidor(Integer principal, Integer ultimo) {
        return principal != null ? principal : ultimo;
    }

    /**
     * A quién se le pide: el primero habilitado, en orden de prioridad (si el
     * principal está deshabilitado, el primer alterno). null si ninguno.
     */
    static ReposicionDTO.Opcion elegirOpcion(List<ReposicionDTO.Opcion> opciones) {
        return opciones.stream().filter(ReposicionDTO.Opcion::habilitado).findFirst().orElse(null);
    }

    /**
     * La cantidad sube hasta lo mínimo que el suplidor vende por pedido
     * ({@code minimoBase} en unidad base), redondeado a presentaciones enteras.
     */
    static BigDecimal ajustarAlMinimo(BigDecimal cantidad, BigDecimal factor, BigDecimal minimoBase) {
        if (cantidad == null || minimoBase == null || minimoBase.signum() <= 0) {
            return cantidad;
        }
        BigDecimal f = factor != null && factor.signum() > 0 ? factor : BigDecimal.ONE;
        return cantidad.max(minimoBase.divide(f, 0, RoundingMode.CEILING));
    }

    /** Costo de la unidad base menos el descuento habitual (para comparar suplidores). */
    static BigDecimal costoNeto(BigDecimal costoUnidad, BigDecimal descuento) {
        if (costoUnidad == null) {
            return null;
        }
        if (descuento == null || descuento.signum() <= 0) {
            return costoUnidad;
        }
        return costoUnidad.multiply(BigDecimal.valueOf(100).subtract(descuento))
                .divide(BigDecimal.valueOf(100), 4, RoundingMode.HALF_UP);
    }

    private static BigDecimal factor(ArticuloEmpaque e) {
        return e != null && e.getFactorConversion() != null && e.getFactorConversion().signum() > 0
                ? e.getFactorConversion() : BigDecimal.ONE;
    }

    /**
     * Lo que se le pediría a este suplidor: en la presentación indicada en su
     * fila (si no, la última en que se le compró), la cantidad para llegar al
     * máximo (al menos su mínimo por pedido) y el costo de su última compra.
     */
    private static ReposicionDTO.Opcion opcion(Articulo a, Proveedor p, Integer prioridad, Integer empaque,
            BigDecimal minimoPedido, BigDecimal descuento, String codigoEnProveedor,
            List<ArticuloEmpaque> delArticulo, BigDecimal enCamino, Map<String, Integer> ultimaPresentacion,
            Map<String, BigDecimal> ultimoCostoUnidad, int diasGenerales) {
        String clave = a.getCodigo() + "/" + p.getCodigo();
        ArticuloEmpaque emp = OrdenDeCompraServiceImpl.presentacionDeCompra(delArticulo,
                empaque != null ? empaque : ultimaPresentacion.get(clave));
        BigDecimal factor = factor(emp);
        BigDecimal cantidad = emp == null ? null : ajustarAlMinimo(OrdenDeCompraServiceImpl.cantidadSugerida(
                a.getExistencia(), a.getMinimo(), a.getMaximo(), enCamino, factor), factor, minimoPedido);
        BigDecimal unidad = ultimoCostoUnidad.get(clave);
        BigDecimal costo = unidad != null ? unidad.multiply(factor).setScale(2, RoundingMode.HALF_UP)
                : CalculoOrdenCompraUtil.costoActual(a, emp, factor);
        return new ReposicionDTO.Opcion(p.getCodigo(), p.getNombre(), prioridad != null ? prioridad : 0,
                !Boolean.FALSE.equals(p.getHabilitado()), emp, cantidad, costo, costoNeto(unidad, descuento),
                CalculoOrdenCompraUtil.diasEntrega(p, diasGenerales), codigoEnProveedor);
    }

    // =====================================================================
    // GENERAR LAS ÓRDENES
    // =====================================================================
    @Override
    @Transactional
    public Resultado generar(List<Linea> lineas) {
        permisos.exigir(Permiso.COMPRA_ORDENES);
        return crearOrdenes(lineas, OrdenDeCompra.ORIGEN_REPOSICION, COMENTARIO);
    }

    /**
     * La reposición nocturna: todo lo que tiene suplidor y presentación de
     * compra, con la cantidad calculada. Sin usuario (no pasa por permisos).
     */
    @Override
    @Transactional
    public Resultado generarAutomatica() {
        List<Linea> lineas = lineasAutomaticas(calcular());
        if (lineas.isEmpty()) {
            return new Resultado(List.of(), List.of());
        }
        return crearOrdenes(lineas, OrdenDeCompra.ORIGEN_AUTOMATICA, COMENTARIO_AUTOMATICA);
    }

    /** De lo calculado, lo que se puede pedir sin que nadie decida: con suplidor, presentación y cantidad. */
    static List<Linea> lineasAutomaticas(List<ReposicionDTO> calculado) {
        return calculado.stream()
                .filter(r -> r.tieneSuplidor() && r.sePuedePedir() && r.cantidad() != null && r.cantidad().signum() > 0)
                .map(r -> new Linea(r.proveedor(), r.articulo().getCodigo(), r.empaque().getCodigo(), r.cantidad(),
                r.costo()))
                .toList();
    }

    private Resultado crearOrdenes(List<Linea> lineas, String origen, String comentario) {
        List<Linea> validas = lineas == null ? List.of() : lineas.stream()
                .filter(l -> l.proveedor() != null && l.articulo() != null && l.empaque() != null
                && l.cantidad() != null && l.cantidad().signum() > 0)
                .toList();
        if (validas.isEmpty()) {
            throw new IllegalArgumentException("Marque al menos un artículo con suplidor y cantidad.");
        }

        Map<Integer, Proveedor> proveedores = proveedorRepo.findAllById(
                validas.stream().map(Linea::proveedor).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Proveedor::getCodigo, Function.identity()));
        Map<Integer, Articulo> articulos = articuloRepo.findAllById(
                validas.stream().map(Linea::articulo).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(Articulo::getCodigo, Function.identity()));
        Map<Integer, ArticuloEmpaque> empaques = empaqueRepo.findAllById(
                validas.stream().map(Linea::empaque).collect(Collectors.toSet())).stream()
                .collect(Collectors.toMap(ArticuloEmpaque::getCodigo, Function.identity()));

        // Si otra orden lo cubrió mientras se revisaba la lista, ya no se pide
        Map<Integer, BigDecimal> transito = transito();
        List<String> omitidos = new ArrayList<>();

        Map<Integer, OrdenDeCompra> porSuplidor = new LinkedHashMap<>();
        Map<String, DetalleOrdendeDeCompra> yaAgregadas = new HashMap<>();
        int generales = configuracion.entero(Parametro.COMPRA_DIAS_ENTREGA);
        for (Linea l : validas) {
            Proveedor p = proveedores.get(l.proveedor());
            Articulo a = articulos.get(l.articulo());
            ArticuloEmpaque e = empaques.get(l.empaque());
            if (p == null || a == null || e == null) {
                throw new IllegalArgumentException("Un suplidor, artículo o presentación de la lista ya no existe."
                        + " Pulse «Recalcular».");
            }
            if (OrdenDeCompraServiceImpl.cantidadSugerida(a.getExistencia(), a.getMinimo(), a.getMaximo(),
                    transito.getOrDefault(a.getCodigo(), BigDecimal.ZERO), BigDecimal.ONE) == null) {
                omitidos.add(a.getDescripcion());
                continue;
            }
            OrdenDeCompra o = porSuplidor.computeIfAbsent(p.getCodigo(),
                    k -> nuevaOrden(p, generales, origen, comentario));
            String clave = p.getCodigo() + "/" + a.getCodigo() + "/" + e.getCodigo();
            DetalleOrdendeDeCompra existente = yaAgregadas.get(clave);
            if (existente != null) {
                existente.setCantidad(existente.getCantidad().add(l.cantidad()));
                continue;
            }
            DetalleOrdendeDeCompra d = linea(a, e, l.cantidad());
            if (l.costo() != null && l.costo().signum() > 0) {
                d.setPrecioUnitario(l.costo()); // lo que costó con este suplidor la última vez
            }
            o.getDetalleOrdendeDeCompraCollection().add(d);
            yaAgregadas.put(clave, d);
        }
        if (porSuplidor.isEmpty() && OrdenDeCompra.ORIGEN_AUTOMATICA.equals(origen)) {
            return new Resultado(List.of(), omitidos); // de noche no es un error: no hacía falta nada
        }
        if (porSuplidor.isEmpty()) {
            throw new IllegalArgumentException("Ya no hace falta pedir nada: otras órdenes cubrieron"
                    + " estos artículos. Pulse «Recalcular».");
        }

        List<OrdenDeCompra> creadas = new ArrayList<>();
        for (OrdenDeCompra o : porSuplidor.values()) {
            OrdenDeCompraServiceImpl.prepararNueva(o); // valida y calcula como una orden hecha a mano
            OrdenDeCompra guardada = ordenRepo.save(o);
            guardada.setNumero(OrdenDeCompraServiceImpl.numero(guardada.getCodigo()));
            creadas.add(guardada);
        }
        return new Resultado(creadas, omitidos);
    }

    private static OrdenDeCompra nuevaOrden(Proveedor p, int diasGenerales, String origen, String comentario) {
        OrdenDeCompra o = new OrdenDeCompra();
        LocalDate hoy = LocalDate.now();
        o.setProveedor(p);
        o.setFecha(new Date());
        o.setFechaDeEntrega(Date.from(hoy.plusDays(CalculoOrdenCompraUtil.diasEntrega(p, diasGenerales))
                .atStartOfDay(ZoneId.systemDefault()).toInstant()));
        o.setComentario(comentario);
        o.setOrigen(origen);
        o.setDetalleOrdendeDeCompraCollection(new ArrayList<>());
        return o;
    }

    /** Línea con el costo actual de la presentación (0 si nunca se compró) y la tasa de ITBIS del artículo. */
    static DetalleOrdendeDeCompra linea(Articulo a, ArticuloEmpaque e, BigDecimal cantidad) {
        BigDecimal factor = e.getFactorConversion() != null && e.getFactorConversion().signum() > 0
                ? e.getFactorConversion() : BigDecimal.ONE;
        BigDecimal costo = CalculoOrdenCompraUtil.costoActual(a, e, factor);
        DetalleOrdendeDeCompra d = new DetalleOrdendeDeCompra();
        d.setArticulo(a);
        d.setArticuloEmpaque(e);
        d.setDescripcionArticulo(a.getDescripcion());
        d.setCantidad(cantidad);
        d.setPrecioUnitario(costo != null ? costo : BigDecimal.ZERO);
        d.setImpuesto(CalculoFacturaUtil.tasaItbis(a));
        return d;
    }

    private Map<Integer, BigDecimal> transito() {
        Map<Integer, BigDecimal> m = new HashMap<>();
        for (Object[] f : ordenRepo.enTransito()) {
            if (f[0] != null && f[1] != null) {
                m.put(((Number) f[0]).intValue(), new BigDecimal(f[1].toString()));
            }
        }
        return m;
    }

    private static BigDecimal cero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }
}
