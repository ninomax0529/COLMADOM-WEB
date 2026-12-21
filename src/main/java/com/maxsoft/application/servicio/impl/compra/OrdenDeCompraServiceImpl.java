package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.dto.OrdenCompraResumenDTO;
import com.maxsoft.application.dto.OrdenPendienteDTO;
import com.maxsoft.application.reporte.compra.OrdenCompraPdf;
import com.maxsoft.application.repo.EmpresaRepo;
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

    public OrdenDeCompraServiceImpl(OrdenDeCompraRepo repo, Permisos permisos, UsuarioActual usuarioActual,
            EmpresaRepo empresaRepo) {
        this.repo = repo;
        this.permisos = permisos;
        this.usuarioActual = usuarioActual;
        this.empresaRepo = empresaRepo;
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
