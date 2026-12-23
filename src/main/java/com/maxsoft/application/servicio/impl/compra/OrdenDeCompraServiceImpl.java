package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.dto.OrdenCompraResumenDTO;
import com.maxsoft.application.dto.OrdenPendienteDTO;
import com.maxsoft.application.reporte.compra.OrdenCompraPdf;
import com.maxsoft.application.dto.SugeridoCompraDTO;
import com.maxsoft.application.repo.ArticuloEmpaqueRepo;
import com.maxsoft.application.repo.ArticuloRepo;
import com.maxsoft.application.repo.EmpresaRepo;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;
import com.maxsoft.application.enums.Permiso;
import com.maxsoft.application.modelo.Articulo;
import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.modelo.DetalleOrdendeDeCompra;
import com.maxsoft.application.modelo.OrdenDeCompra;
import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.repo.OrdenDeCompraRepo;
import com.maxsoft.application.seguridad.Permisos;
import com.maxsoft.application.seguridad.UsuarioActual;
import com.maxsoft.application.servicio.interfaces.compra.OrdenDeCompraService;
import com.maxsoft.application.util.CalculoOrdenCompraUtil;
import com.maxsoft.application.util.RangoFechas;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrdenDeCompraServiceImpl implements OrdenDeCompraService {

    static final int MIN_MOTIVO = 5;
    private static final BigDecimal CIEN = BigDecimal.valueOf(100);

    private final OrdenDeCompraRepo repo;
    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    private final Permisos permisos;
    private final UsuarioActual usuarioActual;
    private final EmpresaRepo empresaRepo;
    private final ArticuloRepo articuloRepo;
    private final ArticuloEmpaqueRepo articuloEmpaqueRepo;
    private final com.maxsoft.application.repo.ArticuloProveedorRepo articuloProveedorRepo;

    public OrdenDeCompraServiceImpl(OrdenDeCompraRepo repo, Permisos permisos, UsuarioActual usuarioActual,
            EmpresaRepo empresaRepo, ArticuloRepo articuloRepo, ArticuloEmpaqueRepo articuloEmpaqueRepo,
            com.maxsoft.application.repo.ArticuloProveedorRepo articuloProveedorRepo) {
        this.articuloProveedorRepo = articuloProveedorRepo;
        this.repo = repo;
        this.permisos = permisos;
        this.usuarioActual = usuarioActual;
        this.empresaRepo = empresaRepo;
        this.articuloRepo = articuloRepo;
        this.articuloEmpaqueRepo = articuloEmpaqueRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public List<OrdenCompraResumenDTO> resumenEntre(LocalDate desde, LocalDate hasta) {
        return repo.resumenEntre(RangoFechas.inicio(desde), RangoFechas.finExclusivo(hasta));
    }

    @Override
    @Transactional(readOnly = true)
    public byte[] pdf(Integer codigo) {
        OrdenDeCompra orden = repo.conDetalle(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La orden de compra #" + codigo + " no existe."));
        return OrdenCompraPdf.generar(orden, List.copyOf(orden.getDetalleOrdendeDeCompraCollection()),
                empresaRepo.findFirstByOrderByCodigoAsc().orElse(null));
    }

    @Override
    public List<OrdenDeCompra> getLista() {
        return repo.findAll();
    }

    @Override
    public List<OrdenDeCompra> getEntre(LocalDate desde, LocalDate hasta) {
        return repo.entre(RangoFechas.inicio(desde), RangoFechas.finExclusivo(hasta));
    }

    @Override
    public Optional<OrdenDeCompra> buscarPorCodigo(Integer codigo) {
        return repo.findById(codigo);
    }

    /**
     * Crea la orden: valida el encabezado y las líneas, recalcula los montos
     * (no se confía en los de la pantalla) y le asigna el número OC-000001,
     * OC-000002... a partir de su código.
     */
    @Override
    @Transactional
    public OrdenDeCompra guardar(OrdenDeCompra orden) {
        permisos.exigir(Permiso.COMPRA_ORDENES);
        if (orden.getCodigo() != null) {
            throw new IllegalStateException("La orden " + orden.getNumero() + " ya está guardada.");
        }
        prepararNueva(orden);
        OrdenDeCompra guardada = repo.save(orden);
        // En la misma transacción: el número sale del código que acaba de asignar la base
        guardada.setNumero(numero(guardada.getCodigo()));
        return guardada;
    }

    @Override
    @Transactional(readOnly = true)
    public String siguienteNumero() {
        Integer ultimo = repo.ultimoCodigo();
        return numero((ultimo != null ? ultimo : 0) + 1);
    }

    /**
     * Edita una orden pendiente: valida y recalcula como una nueva y reemplaza
     * su encabezado y sus líneas (las quitadas se borran). Conserva el número.
     */
    @Override
    @Transactional
    public OrdenDeCompra actualizar(Integer codigo, OrdenDeCompra cambios) {
        permisos.exigir(Permiso.COMPRA_ORDENES);
        OrdenDeCompra orden = repo.bloquear(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La orden de compra #" + codigo + " no existe."));
        exigirEditable(orden);
        prepararNueva(cambios);

        orden.setProveedor(cambios.getProveedor());
        orden.setNombreProveedor(cambios.getNombreProveedor());
        orden.setRnc(cambios.getRnc());
        orden.setPlazo(cambios.getPlazo());
        orden.setFecha(cambios.getFecha());
        orden.setFechaDeEntrega(cambios.getFechaDeEntrega());
        orden.setComentario(cambios.getComentario());
        orden.setSubtotal(cambios.getSubtotal());
        orden.setTotalItbis(cambios.getTotalItbis());
        orden.setTotal(cambios.getTotal());

        // Misma colección (orphanRemoval): las líneas anteriores se borran y entran las nuevas
        orden.getDetalleOrdendeDeCompraCollection().clear();
        for (DetalleOrdendeDeCompra d : cambios.getDetalleOrdendeDeCompraCollection()) {
            d.setOrdenDeCompra(orden);
            orden.getDetalleOrdendeDeCompraCollection().add(d);
        }
        return repo.save(orden);
    }

    /** Solo se edita una orden PENDIENTE de la que no se ha recibido nada. */
    static void exigirEditable(OrdenDeCompra orden) {
        String num = orden.getNumero() != null ? orden.getNumero() : "#" + orden.getCodigo();
        if (Boolean.TRUE.equals(orden.getAnulada()) || "ANULADA".equalsIgnoreCase(orden.getEstado())) {
            throw new IllegalStateException("La orden " + num + " está anulada: no se puede editar.");
        }
        boolean algoRecibido = orden.getDetalleOrdendeDeCompraCollection() != null
                && orden.getDetalleOrdendeDeCompraCollection().stream()
                        .anyMatch(l -> l.getCantidadRecibida() != null && l.getCantidadRecibida().signum() > 0);
        if (!"PENDIENTE".equalsIgnoreCase(orden.getEstado()) || "SI".equalsIgnoreCase(orden.getCompletada())
                || algoRecibido) {
            throw new IllegalStateException("Ya se recibió mercancía de la orden " + num
                    + ": no se puede editar. Anule lo pendiente y haga una orden nueva.");
        }
    }

    /**
     * Artículos que el suplidor entrega (o se le han pedido) y que están en su
     * mínimo o por debajo, contando lo que ya viene en órdenes abiertas. Se
     * sugiere la presentación que el suplidor entregó la última vez.
     */
    @Override
    @Transactional(readOnly = true)
    public List<SugeridoCompraDTO> sugerido(Integer proveedor) {
        if (proveedor == null) {
            return List.of();
        }
        // Última presentación de cada artículo con este suplidor
        Map<Integer, Integer> empaquePorArticulo = new LinkedHashMap<>();
        for (Object[] f : repo.articulosDelProveedor(proveedor)) {
            if (f[0] != null) {
                empaquePorArticulo.putIfAbsent(((Number) f[0]).intValue(),
                        f[1] != null ? ((Number) f[1]).intValue() : null);
            }
        }
        if (empaquePorArticulo.isEmpty()) {
            return List.of();
        }
        Map<Integer, BigDecimal> transito = new HashMap<>();
        for (Object[] f : repo.enTransito()) {
            if (f[0] != null && f[1] != null) {
                transito.put(((Number) f[0]).intValue(), new BigDecimal(f[1].toString()));
            }
        }
        Map<Integer, List<ArticuloEmpaque>> empaques = articuloEmpaqueRepo
                .findByArticuloCodigoIn(empaquePorArticulo.keySet()).stream()
                .collect(Collectors.groupingBy(e -> e.getArticulo().getCodigo()));
        // Los suplidores (principal + alternos) de cada artículo
        Map<Integer, List<com.maxsoft.application.modelo.ArticuloProveedor>> listas = articuloProveedorRepo
                .findByArticuloInOrderByArticuloAscPrioridadAsc(empaquePorArticulo.keySet()).stream()
                .collect(Collectors.groupingBy(com.maxsoft.application.modelo.ArticuloProveedor::getArticulo));

        List<SugeridoCompraDTO> sugeridos = new ArrayList<>();
        for (Articulo a : articuloRepo.findAllById(empaquePorArticulo.keySet())) {
            List<com.maxsoft.application.modelo.ArticuloProveedor> suya = listas.getOrDefault(a.getCodigo(), List.of());
            if (Boolean.FALSE.equals(a.getHabilitado()) || !leTocaAlSuplidor(a, proveedor,
                    suya.stream().map(ap -> ap.getProveedor().getCodigo()).toList())) {
                continue;
            }
            BigDecimal minimoPedido = suya.stream().filter(ap -> proveedor.equals(ap.getProveedor().getCodigo()))
                    .findFirst().map(com.maxsoft.application.modelo.ArticuloProveedor::getCantidadMinima).orElse(null);
            ArticuloEmpaque emp = presentacionDeCompra(empaques.getOrDefault(a.getCodigo(), List.of()),
                    empaquePorArticulo.get(a.getCodigo()));
            if (emp == null) {
                continue;
            }
            BigDecimal enCamino = transito.getOrDefault(a.getCodigo(), BigDecimal.ZERO);
            BigDecimal factor = emp.getFactorConversion() != null && emp.getFactorConversion().signum() > 0
                    ? emp.getFactorConversion() : BigDecimal.ONE;
            BigDecimal cantidad = ReposicionServiceImpl.ajustarAlMinimo(
                    cantidadSugerida(a.getExistencia(), a.getMinimo(), a.getMaximo(), enCamino, factor),
                    factor, minimoPedido);
            if (cantidad != null) {
                sugeridos.add(new SugeridoCompraDTO(a, emp, cero(a.getExistencia()), cero(a.getMinimo()),
                        cero(a.getMaximo()), enCamino, cantidad));
            }
        }
        sugeridos.sort(Comparator.comparing(s -> s.articulo().getDescripcion() != null
                ? s.articulo().getDescripcion() : ""));
        return sugeridos;
    }

    /**
     * Un artículo con suplidor principal se le sugiere solo a ese suplidor; sin
     * principal, a cualquiera que lo haya entregado o se le haya pedido.
     */
    static boolean leTocaAlSuplidor(Articulo a, Integer proveedor) {
        return leTocaAlSuplidor(a, proveedor, List.of());
    }

    /**
     * Con lista de suplidores, se le sugiere a cualquiera de la lista (principal
     * o alterno); sin lista, como antes (el principal, o cualquiera si no tiene).
     */
    static boolean leTocaAlSuplidor(Articulo a, Integer proveedor, List<Integer> suplidoresDelArticulo) {
        if (suplidoresDelArticulo != null && !suplidoresDelArticulo.isEmpty()) {
            return suplidoresDelArticulo.contains(proveedor);
        }
        return a.getProveedorPrincipal() == null || a.getProveedorPrincipal().equals(proveedor);
    }

    /** La presentación que entregó la última vez si se puede comprar; si no, la de compra base (o la primera). */
    static ArticuloEmpaque presentacionDeCompra(List<ArticuloEmpaque> delArticulo, Integer ultima) {
        List<ArticuloEmpaque> deCompra = delArticulo.stream()
                .filter(e -> !Boolean.FALSE.equals(e.getEstado()) && Boolean.TRUE.equals(e.getSeCompraEn()))
                .toList();
        return deCompra.stream().filter(e -> Objects.equals(e.getCodigo(), ultima)).findFirst()
                .or(() -> deCompra.stream().filter(e -> Boolean.TRUE.equals(e.getEsEmpaqueBase())).findFirst())
                .or(() -> deCompra.stream().findFirst())
                .orElse(null);
    }

    /**
     * Cantidad a pedir en la presentación (de factor {@code factor}) para llevar
     * la existencia al máximo (o al mínimo si no tiene máximo), cuando la
     * existencia más lo que viene en camino está en el mínimo o por debajo.
     * null si no hace falta pedir o el artículo no tiene mínimo.
     */
    static BigDecimal cantidadSugerida(BigDecimal existencia, BigDecimal minimo, BigDecimal maximo,
            BigDecimal transito, BigDecimal factor) {
        BigDecimal min = cero(minimo);
        if (min.signum() <= 0) {
            return null;
        }
        BigDecimal disponible = cero(existencia).max(BigDecimal.ZERO).add(cero(transito));
        if (disponible.compareTo(min) > 0) {
            return null;
        }
        BigDecimal objetivo = cero(maximo).max(min);
        BigDecimal falta = objetivo.subtract(disponible);
        if (falta.signum() <= 0) {
            falta = BigDecimal.ONE; // justo en el mínimo sin máximo: al menos una presentación
        }
        BigDecimal f = factor != null && factor.signum() > 0 ? factor : BigDecimal.ONE;
        return falta.divide(f, 0, RoundingMode.CEILING).max(BigDecimal.ONE);
    }

    private static BigDecimal cero(BigDecimal v) {
        return v != null ? v : BigDecimal.ZERO;
    }

    /** OC-000012 para el código 12. */
    static String numero(Integer codigo) {
        return String.format("OC-%06d", codigo);
    }

    /** Valida la orden nueva y deja listos su estado, sus líneas y sus totales. */
    static void prepararNueva(OrdenDeCompra orden) {
        Proveedor p = orden.getProveedor();
        if (p == null) {
            throw new IllegalArgumentException("Seleccione el proveedor.");
        }
        if (Boolean.FALSE.equals(p.getHabilitado())) {
            throw new IllegalArgumentException("El proveedor " + p.getNombre() + " está deshabilitado.");
        }
        List<DetalleOrdendeDeCompra> lineas = orden.getDetalleOrdendeDeCompraCollection() != null
                ? List.copyOf(orden.getDetalleOrdendeDeCompraCollection()) : List.of();
        if (lineas.isEmpty()) {
            throw new IllegalArgumentException("Agregue al menos un artículo a la orden.");
        }
        if (orden.getFecha() == null) {
            orden.setFecha(new Date());
        }
        if (orden.getFechaDeEntrega() != null && aLocalDate(orden.getFechaDeEntrega()).isBefore(aLocalDate(orden.getFecha()))) {
            throw new IllegalArgumentException("La fecha de entrega no puede ser anterior a la fecha de la orden.");
        }

        Set<String> presentaciones = new HashSet<>();
        for (DetalleOrdendeDeCompra d : lineas) {
            validarLinea(d);
            if (!presentaciones.add(d.getArticulo().getCodigo() + "/" + d.getArticuloEmpaque().getCodigo())) {
                throw new IllegalArgumentException("'" + d.getArticulo().getDescripcion()
                        + "' está dos veces con la misma presentación.");
            }
            ArticuloEmpaque e = d.getArticuloEmpaque();
            d.setCodigo(null);
            d.setOrdenDeCompra(orden);
            if (d.getDescripcionArticulo() == null || d.getDescripcionArticulo().isBlank()) {
                d.setDescripcionArticulo(d.getArticulo().getDescripcion());
            }
            d.setFactorConversion(e.getFactorConversion() != null && e.getFactorConversion().signum() > 0
                    ? e.getFactorConversion() : BigDecimal.ONE);
            d.setUnidad(e.getUnidadEmpaque());
            d.setImpuesto(d.getImpuesto() != null ? d.getImpuesto() : BigDecimal.ZERO);
            d.setCantidadRecibida(BigDecimal.ZERO);
            d.setPendiente(d.getCantidad());
            CalculoOrdenCompraUtil.calcularLinea(d);
        }

        BigDecimal[] t = CalculoOrdenCompraUtil.totales(lineas);
        orden.setSubtotal(t[0]);
        orden.setTotalItbis(t[1]);
        orden.setTotal(t[2]);
        orden.setNombreProveedor(p.getNombre());
        orden.setRnc(p.getRnc());
        orden.setPlazo(p.getPlazo());
        orden.setEstado("PENDIENTE");
        orden.setCompletada("NO");
        orden.setAnulada(false);
        orden.setFacturada(false);
    }

    private static void validarLinea(DetalleOrdendeDeCompra d) {
        Articulo a = d.getArticulo();
        if (a == null) {
            throw new IllegalArgumentException("Hay una línea sin artículo.");
        }
        String nombre = "'" + a.getDescripcion() + "'";
        if (Boolean.FALSE.equals(a.getHabilitado())) {
            throw new IllegalArgumentException(nombre + " está deshabilitado: no se puede pedir.");
        }
        ArticuloEmpaque e = d.getArticuloEmpaque();
        if (e == null) {
            throw new IllegalArgumentException("Seleccione la presentación de " + nombre + ".");
        }
        if (e.getArticulo() != null && !Objects.equals(e.getArticulo().getCodigo(), a.getCodigo())) {
            throw new IllegalArgumentException("La presentación elegida no es de " + nombre + ".");
        }
        if (Boolean.FALSE.equals(e.getEstado())) {
            throw new IllegalArgumentException("La presentación elegida de " + nombre + " está inactiva.");
        }
        if (d.getCantidad() == null || d.getCantidad().signum() <= 0) {
            throw new IllegalArgumentException("La cantidad de " + nombre + " debe ser mayor que cero.");
        }
        if (d.getPrecioUnitario() == null || d.getPrecioUnitario().signum() < 0) {
            throw new IllegalArgumentException("El precio de " + nombre + " no puede ser negativo.");
        }
        BigDecimal porc = d.getImpuesto();
        if (porc != null && (porc.signum() < 0 || porc.compareTo(CIEN) > 0)) {
            throw new IllegalArgumentException("El % de ITBIS de " + nombre + " debe estar entre 0 y 100.");
        }
    }

    private static LocalDate aLocalDate(Date fecha) {
        return new Date(fecha.getTime()).toInstant().atZone(ZoneId.systemDefault()).toLocalDate();
    }

    /**
     * Anula la orden. Una orden recibida completa no se anula (se anula la
     * recepción); a una PARCIAL se le cancela lo pendiente y lo recibido se queda.
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public OrdenDeCompra anularOrden(Integer codigoOrden, String motivo) {
        permisos.exigir(Permiso.COMPRA_ORDENES);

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
        orden.setFechaAnulada(new Date());
        String nota = "ANULADA por " + usuarioActual.nombre(null) + ": " + motivo.trim();
        String comentario = orden.getComentario() != null && !orden.getComentario().isBlank()
                ? orden.getComentario() + " | " + nota : nota;
        orden.setComentario(comentario.length() > 255 ? comentario.substring(0, 255) : comentario);
        return repo.save(orden);
    }

    @Override
    public List<OrdenPendienteDTO> ordenesPorRecibir() {
        return repo.ordenesPorRecibir();
    }

    @Override
    public Optional<OrdenDeCompra> conDetalle(Integer codigo) {
        return codigo == null ? Optional.empty() : repo.conDetalle(codigo);
    }

    @Override
    public List<DetalleOrdendeDeCompra> getDetalle(int oc) {
        return repo.getDetalle(oc);
    }
}
