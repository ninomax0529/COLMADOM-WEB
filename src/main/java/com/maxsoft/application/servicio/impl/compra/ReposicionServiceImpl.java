package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.dto.ReposicionDTO;
import com.maxsoft.application.enums.Parametro;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.repo.ArticuloEmpaqueRepo;
import com.maxsoft.application.repo.ArticuloRepo;
import com.maxsoft.application.repo.OrdenDeCompraRepo;
import com.maxsoft.application.repo.ProveedorRepo;
import com.maxsoft.application.seguridad.Permisos;
import com.maxsoft.application.servicio.interfaces.compra.ReposicionService;
import com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService;
import com.maxsoft.application.util.CalculoFacturaUtil;
import com.maxsoft.application.util.CalculoOrdenCompraUtil;
import java.math.BigDecimal;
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

    public ReposicionServiceImpl(OrdenDeCompraRepo ordenRepo, ArticuloRepo articuloRepo,
            ArticuloEmpaqueRepo empaqueRepo, ProveedorRepo proveedorRepo, ConfiguracionService configuracion,
            Permisos permisos) {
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

        // Historial: el último suplidor de cada artículo y la última presentación por suplidor
        Map<Integer, Integer> ultimoSuplidor = new HashMap<>();
        Map<String, Integer> ultimaPresentacion = new HashMap<>();
        for (Object[] f : ordenRepo.comprasDe(codigos)) {
            int art = ((Number) f[0]).intValue();
            int prov = ((Number) f[1]).intValue();
            ultimoSuplidor.putIfAbsent(art, prov);
            if (f[2] != null) {
                ultimaPresentacion.putIfAbsent(art + "/" + prov, ((Number) f[2]).intValue());
            }
        }

        Set<Integer> suplidores = new HashSet<>(ultimoSuplidor.values());
        faltan.stream().map(Articulo::getProveedorPrincipal).filter(Objects::nonNull).forEach(suplidores::add);
        Map<Integer, Proveedor> proveedores = proveedorRepo.findAllById(suplidores).stream()
                .collect(Collectors.toMap(Proveedor::getCodigo, Function.identity()));
        Map<Integer, List<ArticuloEmpaque>> empaques = empaqueRepo.findByArticuloCodigoIn(codigos).stream()
                .collect(Collectors.groupingBy(e -> e.getArticulo().getCodigo()));

        List<ReposicionDTO> lista = new ArrayList<>();
        for (Articulo a : faltan) {
            boolean porPrincipal = a.getProveedorPrincipal() != null;
            Integer elegido = elegirSuplidor(a.getProveedorPrincipal(), ultimoSuplidor.get(a.getCodigo()));
            Proveedor p = elegido != null ? proveedores.get(elegido) : null;
            if (p != null && Boolean.FALSE.equals(p.getHabilitado())) {
                p = null; // a un suplidor deshabilitado no se le pide: queda «sin suplidor»
            }
            ArticuloEmpaque emp = OrdenDeCompraServiceImpl.presentacionDeCompra(
                    empaques.getOrDefault(a.getCodigo(), List.of()),
                    p != null ? ultimaPresentacion.get(a.getCodigo() + "/" + p.getCodigo()) : null);
            BigDecimal factor = emp != null && emp.getFactorConversion() != null
                    && emp.getFactorConversion().signum() > 0 ? emp.getFactorConversion() : BigDecimal.ONE;
            BigDecimal enCamino = transito.getOrDefault(a.getCodigo(), BigDecimal.ZERO);
            lista.add(new ReposicionDTO(a, emp, p != null ? p.getCodigo() : null, p != null ? p.getNombre() : null,
                    p != null && porPrincipal, cero(a.getExistencia()), cero(a.getMinimo()), cero(a.getMaximo()),
                    enCamino, OrdenDeCompraServiceImpl.cantidadSugerida(a.getExistencia(), a.getMinimo(),
                            a.getMaximo(), enCamino, factor),
                    CalculoOrdenCompraUtil.costoActual(a, emp, factor)));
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
                .map(r -> new Linea(r.proveedor(), r.articulo().getCodigo(), r.empaque().getCodigo(), r.cantidad()))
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
