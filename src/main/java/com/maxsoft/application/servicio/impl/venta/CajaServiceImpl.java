/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.venta;

import com.maxsoft.application.dto.ResumenCajaDTO;
import com.maxsoft.application.modelo.Caja;
import com.maxsoft.application.modelo.CajaTurno;
import com.maxsoft.application.modelo.DesgloseCaja;
import com.maxsoft.application.modelo.Empresa;
import com.maxsoft.application.modelo.MovimientosCaja;
import com.maxsoft.application.repo.CajaTurnoRepo;
import com.maxsoft.application.repo.DesgloseCajaRepo;
import com.maxsoft.application.repo.MovimientoCajaRepo;
import com.maxsoft.application.servicio.interfaces.venta.CajaService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

@Service
public class CajaServiceImpl implements CajaService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    @Autowired
    private CajaTurnoRepo cajaTurnoRepo;

    @Autowired
    private com.maxsoft.application.repo.CajaRepo cajaRepo;

    /** La caja de esta computadora (cookie del navegador). */
    @Autowired
    private CajaTerminal cajaTerminal;

    @Autowired
    private MovimientoCajaRepo movimientoCajaRepository;

    @Autowired
    private DesgloseCajaRepo desgloseCajaRepository;

    @Autowired
    private com.maxsoft.application.repo.EmpresaRepo empresaRepo;

    /** Pedidos de delivery sin liquidar (el repo, no el servicio: evita dependencia circular). */
    @Autowired
    private com.maxsoft.application.repo.LiquidacionDeliveryRepo liquidacionDeliveryRepo;

    /** Mismo código que usan el POS y la liquidación para las facturas de delivery. */
    private static final int ESTADO_FACTURA_DELIVERY = 1;

    @Override
    @Transactional(readOnly = true)
    public List<String> pedidosDeliverySinLiquidar() {
        return pedidosDeliverySinLiquidar(cajaDeEstaTerminal().orElse(null));
    }

    /**
     * Los pedidos de delivery en la calle que salieron de esa caja (los que no
     * se sabe de qué caja salieron cuentan para todas). Con caja null, todos.
     */
    private List<String> pedidosDeliverySinLiquidar(Caja caja) {
        java.text.DecimalFormat moneda = new java.text.DecimalFormat("#,##0.00");
        return liquidacionDeliveryRepo.findPendientesTodos(ESTADO_FACTURA_DELIVERY).stream()
                .filter(f -> esDeLaCaja(f, caja))
                .map(f -> "#" + f.getCodigo()
                        + " · " + (f.getDelivery() != null && f.getDelivery().getNombre() != null
                                ? f.getDelivery().getNombre() : "motorista")
                        + (f.getNombreCliente() != null && !f.getNombreCliente().isBlank()
                                ? " · " + f.getNombreCliente() : "")
                        + " · RD$ " + moneda.format(f.getTotal() != null ? f.getTotal() : BigDecimal.ZERO))
                .toList();
    }

    /**
     * No se cierra la caja con pedidos de delivery en la calle: el dinero que
     * trae el motorista entra a la caja al liquidar. Primero se liquidan, se
     * marcan como regreso y se anulan, o se reenvían y liquidan.
     */
    private void exigirSinDeliveryPendiente(CajaTurno turno) {
        List<String> pendientes = pedidosDeliverySinLiquidar(turno.getCaja());
        if (!pendientes.isEmpty()) {
            throw new IllegalStateException("No se puede cerrar la caja: hay " + pendientes.size()
                    + (pendientes.size() == 1 ? " pedido de delivery sin liquidar (" : " pedidos de delivery sin liquidar (")
                    + String.join("; ", pendientes.stream().limit(5).toList())
                    + (pendientes.size() > 5 ? "; ..." : "")
                    + "). Liquídelos o anúlelos antes de cerrar.");
        }
    }

    private static final String ABIERTA = "ABIERTA";

    /** Turno abierto, sin importar mayúsculas ni espacios (hubo turnos viejos con «Abierta»). */
    private static boolean esAbierto(CajaTurno turno) {
        return turno != null && turno.getEstado() != null && ABIERTA.equalsIgnoreCase(turno.getEstado().trim());
    }

    /** Hora de corte y bloqueo del turno vencido (parámetros de Ventas / POS). */
    @Autowired
    private com.maxsoft.application.servicio.interfaces.configuracion.ConfiguracionService configuracion;

    private static final java.time.format.DateTimeFormatter FECHA_HORA
            = java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy h:mm a", new java.util.Locale("es", "DO"));

    @Override
    public LocalDateTime vencimiento(CajaTurno turno) {
        if (turno == null || turno.getFechaApertura() == null) {
            return null;
        }
        return CajaService.venceEl(turno.getFechaApertura(),
                configuracion.entero(com.maxsoft.application.enums.Parametro.CAJA_HORA_CORTE));
    }

    @Override
    public boolean estaVencido(CajaTurno turno) {
        LocalDateTime vence = vencimiento(turno);
        return esAbierto(turno) && vence != null && !LocalDateTime.now().isBefore(vence);
    }

    @Override
    public boolean cerradoConAtraso(CajaTurno turno) {
        LocalDateTime vence = vencimiento(turno);
        return turno != null && !esAbierto(turno) && turno.getFechaCierre() != null && vence != null
                && !turno.getFechaCierre().isBefore(vence);
    }

    @Override
    public boolean tocaAvisoDeCierre(CajaTurno turno) {
        return esAbierto(turno) && !estaVencido(turno)
                && CajaService.esHoraDeAviso(LocalDateTime.now(),
                        configuracion.entero(com.maxsoft.application.enums.Parametro.CAJA_HORA_AVISO),
                        configuracion.entero(com.maxsoft.application.enums.Parametro.CAJA_HORA_CORTE));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CajaTurno> turnosVencidos() {
        return turnosAbiertos().stream().filter(this::estaVencido).toList();
    }

    @Override
    public void exigirVigente(CajaTurno turno) {
        if (estaVencido(turno)
                && configuracion.booleano(com.maxsoft.application.enums.Parametro.CAJA_BLOQUEAR_VENCIDA)) {
            throw new IllegalStateException(mensajeVencido(turno));
        }
    }

    @Override
    public String mensajeVencido(CajaTurno turno) {
        String caja = turno.getCaja() != null ? turno.getCaja().getNombre() : "La caja";
        return caja + " está abierta desde el " + turno.getFechaApertura().format(FECHA_HORA)
                + (turno.getCajeroApertura() != null ? " (" + turno.getCajeroApertura() + ")" : "")
                + " y venció el " + vencimiento(turno).format(FECHA_HORA)
                + ". Ciérrela con su conteo para seguir vendiendo.";
    }

    @Override
    public Optional<CajaTurno> obtenerCajaAbierta() {
        Optional<Caja> caja = cajaDeEstaTerminal();
        if (caja.isPresent()) {
            return cajaTurnoRepo.findFirstByCajaAndEstado(caja.get(), ABIERTA);
        }
        // Sin caja elegida (o un proceso automático): solo si hay un único turno abierto
        List<CajaTurno> abiertos = cajaTurnoRepo.findByEstadoOrderByIdAsc(ABIERTA);
        return abiertos.size() == 1 ? Optional.of(abiertos.get(0)) : Optional.empty();
    }

    @Override
    public Optional<Caja> cajaDeEstaTerminal() {
        Integer codigo = cajaTerminal.codigo();
        if (codigo != null) {
            Optional<Caja> elegida = cajaRepo.findById(codigo).filter(c -> Boolean.TRUE.equals(c.getActiva()));
            if (elegida.isPresent()) {
                return elegida;
            }
        }
        List<Caja> activas = cajaRepo.findByActivaTrueOrderByNombreAsc();
        return activas.size() == 1 ? Optional.of(activas.get(0)) : Optional.empty();
    }

    @Override
    public boolean hayQueElegirCaja() {
        return cajaDeEstaTerminal().isEmpty() && !cajaRepo.findByActivaTrueOrderByNombreAsc().isEmpty();
    }

    @Override
    public void elegirCajaDeEstaTerminal(Integer codigoCaja) {
        Caja caja = cajaRepo.findById(codigoCaja)
                .filter(c -> Boolean.TRUE.equals(c.getActiva()))
                .orElseThrow(() -> new IllegalArgumentException("La caja no existe o está desactivada."));
        cajaTerminal.fijar(caja.getCodigo());
    }

    @Override
    public List<Caja> cajasActivas() {
        return cajaRepo.findByActivaTrueOrderByNombreAsc();
    }

    @Override
    public List<Caja> todasLasCajas() {
        return cajaRepo.findAll(org.springframework.data.domain.Sort.by("nombre"));
    }

    @Override
    public Caja cajaDeFactura(com.maxsoft.application.modelo.FacturaDeVenta factura) {
        if (factura == null || factura.getCajaTurno() == null) {
            return null;
        }
        return cajaTurnoRepo.findById(factura.getCajaTurno().intValue()).map(CajaTurno::getCaja).orElse(null);
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public java.util.Map<Long, String> etiquetasDeTurnos(java.util.Collection<Long> turnos) {
        java.util.Map<Long, String> mapa = new java.util.HashMap<>();
        if (turnos == null || turnos.isEmpty()) {
            return mapa;
        }
        List<Integer> ids = turnos.stream().filter(java.util.Objects::nonNull)
                .map(Long::intValue).distinct().toList();
        for (CajaTurno t : cajaTurnoRepo.findAllById(ids)) {
            if (t.getCaja() != null) {
                mapa.put(t.getId(), t.getCaja().getEtiqueta());
            }
        }
        return mapa;
    }

    @Override
    public List<CajaTurno> turnosAbiertos() {
        return cajaTurnoRepo.findByEstadoOrderByIdAsc(ABIERTA);
    }

    @Override
    @Transactional
    public Caja guardarCaja(Caja caja) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.VENTA_CAJAS);
        String nombre = CajaService.validarNombreCaja(caja.getNombre());
        boolean repetido = cajaRepo.findAll().stream()
                .anyMatch(c -> !c.getCodigo().equals(caja.getCodigo()) && c.getNombre().equalsIgnoreCase(nombre));
        if (repetido) {
            throw new IllegalArgumentException("Ya existe una caja llamada " + nombre + ".");
        }
        boolean activa = !Boolean.FALSE.equals(caja.getActiva());
        if (!activa && caja.getCodigo() != null) {
            Caja actual = cajaRepo.findById(caja.getCodigo())
                    .orElseThrow(() -> new IllegalArgumentException("La caja no existe."));
            if (cajaTurnoRepo.findFirstByCajaAndEstado(actual, ABIERTA).isPresent()) {
                throw new IllegalStateException(actual.getNombre() + " tiene un turno abierto: ciérrelo antes de desactivarla.");
            }
            boolean otraActiva = cajaRepo.findByActivaTrueOrderByNombreAsc().stream()
                    .anyMatch(c -> !c.getCodigo().equals(caja.getCodigo()));
            if (!otraActiva) {
                throw new IllegalStateException("Debe quedar al menos una caja activa.");
            }
        }
        caja.setNombre(nombre);
        caja.setActiva(activa);
        return cajaRepo.save(caja);
    }

    @Override
    @Transactional
    public CajaTurno abrirCaja(BigDecimal montoApertura, String cajero, String observaciones) {
        Caja caja = cajaDeEstaTerminal().orElseThrow(() -> new IllegalStateException(
                "Elija primero en qué caja cobra esta computadora."));
        return abrirEn(caja.getCodigo(), montoApertura, cajero, observaciones);
    }

    @Override
    @Transactional
    public CajaTurno abrirCaja(Integer codigoCaja, BigDecimal montoApertura, String cajero, String observaciones) {
        if (codigoCaja == null) {
            throw new IllegalArgumentException("Elija la caja que va a abrir.");
        }
        CajaTurno turno = abrirEn(codigoCaja, montoApertura, cajero, observaciones);
        // Esta computadora cobra desde ahora en la caja que abrió
        cajaTerminal.fijar(codigoCaja);
        return turno;
    }

    /** Abre el turno en esa caja, bloqueándola para que dos aperturas a la vez no la abran dos veces. */
    private CajaTurno abrirEn(Integer codigoCaja, BigDecimal montoApertura, String cajero, String observaciones) {
        montoApertura = CajaService.validarFondoApertura(montoApertura);
        observaciones = observaciones != null && !observaciones.isBlank() ? observaciones.trim() : null;
        Caja caja = cajaRepo.findParaAbrir(codigoCaja)
                .filter(c -> Boolean.TRUE.equals(c.getActiva()))
                .orElseThrow(() -> new IllegalArgumentException("La caja no existe o está desactivada."));
        if (cajaTurnoRepo.findFirstByCajaAndEstado(caja, ABIERTA).isPresent()) {
            throw new IllegalStateException(caja.getNombre() + " ya tiene un turno abierto.");
        }

        CajaTurno nuevoTurno = new CajaTurno();
        nuevoTurno.setCaja(caja);
        nuevoTurno.setFechaApertura(LocalDateTime.now());
        nuevoTurno.setMontoApertura(montoApertura);
        nuevoTurno.setCajeroApertura(cajero);
        nuevoTurno.setEstado("ABIERTA");
        nuevoTurno.setObservaciones(observaciones);

        nuevoTurno.setVentasEfectivoEsperadas(montoApertura);
        nuevoTurno.setVentasTarjeta(BigDecimal.ZERO);
        nuevoTurno.setVentasFiado(BigDecimal.ZERO);

        return cajaTurnoRepo.save(nuevoTurno);
    }

    @Override
    public List<BigDecimal> fondosRecientes() {
        return cajaDeEstaTerminal().map(c -> fondosRecientes(c.getCodigo())).orElse(List.of());
    }

    @Override
    public List<BigDecimal> fondosRecientes(Integer codigoCaja) {
        if (codigoCaja == null) {
            return List.of();
        }
        return cajaRepo.findById(codigoCaja)
                .map(c -> cajaTurnoRepo.findTop10ByCajaOrderByIdDesc(c).stream()
                        .map(CajaTurno::getMontoApertura).filter(java.util.Objects::nonNull).toList())
                .orElse(List.of());
    }

    @Override
    @Transactional
    public MovimientosCaja registrarMovimiento(Integer cajaTurnoId, String tipo, BigDecimal monto, String descripcion, String usuario) {
        CajaTurno turno = cajaTurnoRepo.findById(cajaTurnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));

        if (!esAbierto(turno)) {
            throw new IllegalStateException("No se pueden registrar movimientos en una caja cerrada.");
        }
        exigirVigente(turno);

        MovimientosCaja movimiento = new MovimientosCaja();
        movimiento.setCajaTurno(turno);
        movimiento.setTipo(tipo); // "RETIRO", "GASTO_MENOR", "INGRESO_EXTRA"
        movimiento.setMonto(monto);
        movimiento.setDescripcion(descripcion);
        movimiento.setFechaHora(LocalDateTime.now());
        movimiento.setUsuario(usuario);

        return movimientoCajaRepository.save(movimiento);
    }

    @Override
    @Transactional
    public MovimientosCaja registrarMovimientoPos(Integer cajaTurnoId, String tipoPos, BigDecimal monto, String descripcion, String usuario) {
        
        CajaTurno turno = cajaTurnoRepo.findById(cajaTurnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));

        if (!esAbierto(turno)) {
            throw new IllegalStateException("No se pueden registrar movimientos en una caja cerrada.");
        }
        // Turno vencido: solo lo de liquidar su delivery (para poder cerrarlo)
        if (!CajaService.sePermiteEnTurnoVencido(tipoPos)) {
            exigirVigente(turno);
        }

        MovimientosCaja movimiento = new MovimientosCaja();
        movimiento.setCajaTurno(turno);
        movimiento.setTipo("POS_" + tipoPos);
        movimiento.setMonto(monto);
        movimiento.setDescripcion(descripcion);
        movimiento.setFechaHora(LocalDateTime.now());
        movimiento.setUsuario(usuario);

        return movimientoCajaRepository.save(movimiento);
    }

    @Override
    public CajaTurno guardar(CajaTurno obj) {
       return  cajaTurnoRepo.save(obj);
    }

    @Override
    public CajaTurno cerrarCaja(CajaTurno cajaTurnoId) {
        permisos.exigir(com.maxsoft.application.enums.OperacionSupervisor.CIERRE_CAJA);

         return cajaTurnoRepo.save(cajaTurnoId);
    }

    @Override
    @Transactional(readOnly = true)
    public ResumenCajaDTO obtenerResumenCaja(Integer cajaTurnoId) {
        CajaTurno turno = cajaTurnoRepo.findById(cajaTurnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));
        return calcularResumen(turno);
    }

    @Override
    @Transactional(readOnly = true)
    public void validarEfectivoDisponible(Integer cajaTurnoId, BigDecimal monto, String operacion) {

        if (monto == null || monto.signum() <= 0) {
            return;
        }
        CajaTurno turno = cajaTurnoRepo.findById(cajaTurnoId)
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));
        BigDecimal disponible = calcularResumen(turno).getEfectivoEsperado();
        if (monto.compareTo(disponible) > 0) {
            throw new com.maxsoft.application.servicio.interfaces.venta.EfectivoInsuficienteException(
                    operacion, monto, disponible);
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public MovimientosCaja registrarFondoExtra(BigDecimal monto, String motivo, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.OperacionSupervisor.MOVIMIENTO_CAJA);

        if (monto == null || monto.signum() <= 0) {
            throw new IllegalArgumentException("Ingrese un monto mayor que cero.");
        }
        if (motivo == null || motivo.isBlank()) {
            throw new IllegalArgumentException("Indique el motivo o quién entrega el efectivo.");
        }
        CajaTurno turno = obtenerCajaAbierta()
                .orElseThrow(() -> new IllegalStateException("Debe abrir una caja para agregarle efectivo."));

        return registrarMovimientoPos(turno.getId().intValue(), TIPO_FONDO_EXTRA,
                monto.setScale(2, java.math.RoundingMode.HALF_UP), // entra a la gaveta
                "Fondo extra: " + motivo.trim(),
                usuarioActual.nombre(usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public String generarComprobanteFondoExtraHtml(Long movimientoId) {

        MovimientosCaja mov = movimientoCajaRepository.findOneById(movimientoId)
                .orElseThrow(() -> new IllegalArgumentException("Movimiento de caja #" + movimientoId + " no encontrado."));
        if (!("POS_" + TIPO_FONDO_EXTRA).equals(mov.getTipo())) {
            throw new IllegalArgumentException("El movimiento #" + movimientoId + " no es un fondo extra.");
        }

        Empresa empresa = empresaRepo.findFirstByOrderByCodigoAsc().orElse(null);
        String fecha = mov.getFechaHora() != null
                ? mov.getFechaHora().format(java.time.format.DateTimeFormatter.ofPattern("dd/MM/yyyy hh:mm a"))
                : "";
        String motivo = mov.getDescripcion() != null ? mov.getDescripcion().replaceFirst("^Fondo extra: ", "") : "";
        Integer turno = mov.getCajaTurno() != null && mov.getCajaTurno().getId() != null
                ? mov.getCajaTurno().getId().intValue() : null;

        StringBuilder h = new StringBuilder();
        h.append("<!doctype html><html><head><meta charset='utf-8'><title>Fondo extra #").append(mov.getId()).append("</title>")
                .append("<style>@page{size:80mm auto;margin:3mm}body{font-family:'Courier New',monospace;font-size:12px;width:72mm;margin:0}")
                .append(".c{text-align:center}.b{font-weight:bold}.g{font-size:16px}hr{border:0;border-top:1px dashed #000;margin:6px 0}")
                .append("table{width:100%;border-collapse:collapse}td{padding:1px 0;vertical-align:top}td.r{text-align:right}")
                .append(".f{margin-top:36px;border-top:1px solid #000;text-align:center;padding-top:2px}</style></head><body>");
        if (empresa != null) {
            h.append("<div class='c b'>").append(esc(empresa.getNombre())).append("</div>")
                    .append("<div class='c'>").append(esc(empresa.getDiereccion())).append("</div>")
                    .append("<div class='c'>Tel: ").append(esc(empresa.getTelefono()))
                    .append(" &nbsp;RNC: ").append(esc(empresa.getRnc())).append("</div>");
        }
        h.append("<hr><div class='c b'>COMPROBANTE DE ENTRADA DE EFECTIVO</div><div class='c'>(FONDO EXTRA DE CAJA)</div><hr>")
                .append("<table>")
                .append("<tr><td>No.:</td><td class='r b'>").append(mov.getId()).append("</td></tr>")
                .append("<tr><td>Fecha:</td><td class='r'>").append(fecha).append("</td></tr>")
                .append("<tr><td>Turno de caja:</td><td class='r'>").append(turno != null ? turno : "").append("</td></tr>")
                .append("<tr><td>Registrado por:</td><td class='r'>").append(esc(mov.getUsuario())).append("</td></tr>")
                .append("</table><hr>")
                .append("<div>Motivo / Entregado por:</div><div class='b'>").append(esc(motivo)).append("</div><hr>")
                .append("<table><tr><td class='b g'>MONTO:</td><td class='r b g'>RD$ ")
                .append(String.format("%,.2f", mov.getMonto())).append("</td></tr></table><hr>")
                .append("<div class='f'>Entregado por</div><div class='f'>Recibido por (cajero)</div>")
                .append("</body></html>");
        return h.toString();
    }

    @Override
    @Transactional(readOnly = true)
    public String generarTicketCierreHtml(Long cajaTurnoId, boolean reimpresion) {
        CajaTurno turno = cajaTurnoRepo.findById(cajaTurnoId.intValue())
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));
        Empresa empresa = empresaRepo.findFirstByOrderByCodigoAsc().orElse(null);
        return TicketCierreCaja.html(empresa, turno, calcularResumen(turno),
                movimientoCajaRepository.findByCajaTurnoOrderByFechaHoraAscIdAsc(turno), LocalDateTime.now(),
                reimpresion, vencimiento(turno), desgloseCajaRepository.findByCajaTurnoId(turno.getId()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<CajaTurno> getTurnos(java.time.LocalDate desde, java.time.LocalDate hasta) {
        java.time.LocalDate d = desde != null ? desde : java.time.LocalDate.now();
        java.time.LocalDate h = hasta != null ? hasta : d;
        if (h.isBefore(d)) {
            java.time.LocalDate t = d;
            d = h;
            h = t;
        }
        return cajaTurnoRepo.findByFechaAperturaBetweenOrderByFechaAperturaDesc(
                d.atStartOfDay(), h.plusDays(1).atStartOfDay().minusNanos(1));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientosCaja> getMovimientos(Long cajaTurnoId) {
        CajaTurno turno = cajaTurnoRepo.findById(cajaTurnoId.intValue())
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));
        return movimientoCajaRepository.findByCajaTurnoOrderByFechaHoraAscIdAsc(turno);
    }

    private static String esc(String s) {
        if (s == null) {
            return "";
        }
        return s.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                .replace("\"", "&quot;").replace("'", "&#39;");
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CajaTurno cerrarCaja(Integer cajaTurnoId, String cajeroCierre, BigDecimal montoContado, String observacion) {
        return cerrar(cajaTurnoId, cajeroCierre, montoContado, observacion, null);
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public CajaTurno cerrarCajaConDesglose(Integer cajaTurnoId, String cajeroCierre,
            java.util.Map<Integer, Integer> conteo, String observacion) {
        // El contado es la suma del desglose (valida denominaciones y cantidades)
        BigDecimal total = CajaService.totalDesglose(conteo);
        return cerrar(cajaTurnoId, cajeroCierre, total, observacion, conteo);
    }

    /** Cierre del turno; con {@code conteo} guarda además el desglose por billetes y monedas. */
    private CajaTurno cerrar(Integer cajaTurnoId, String cajeroCierre, BigDecimal montoContado, String observacion,
            java.util.Map<Integer, Integer> conteo) {
        permisos.exigir(com.maxsoft.application.enums.OperacionSupervisor.CIERRE_CAJA);
        // Bloqueado: si otra pantalla está cerrando este mismo turno, espera y lo ve cerrado
        CajaTurno turno = cajaTurnoRepo.findParaCerrar(cajaTurnoId.longValue())
                .orElseThrow(() -> new IllegalArgumentException("Turno de caja no encontrado."));

        if (!esAbierto(turno)) {
            throw new IllegalStateException("La caja ya se encuentra cerrada"
                    + (turno.getCajeroCierre() != null ? " (la cerró " + turno.getCajeroCierre() + ")" : "") + ".");
        }
        exigirSinDeliveryPendiente(turno);
        montoContado = CajaService.validarEfectivoContado(montoContado);

        ResumenCajaDTO resumen = calcularResumen(turno);
        BigDecimal efectivoEsperado = resumen.getEfectivoEsperado();
        // Con el esperado recalculado: si hay sobrante o faltante, el motivo es obligatorio
        String obs = CajaService.validarObservacionCierre(montoContado.subtract(efectivoEsperado), observacion);

        turno.setObservacionCierre(obs);
        turno.setFechaCierre(LocalDateTime.now());
        turno.setMontoCierreReal(montoContado);
        turno.setVentasEfectivoEsperadas(efectivoEsperado);
        turno.setVentasTarjeta(resumen.getVentasTarjeta());
        turno.setVentasTransferencia(resumen.getVentasTransferencia());
        turno.setCobrosCheque(resumen.getCobrosCheque());
        turno.setDiferencia(montoContado.subtract(efectivoEsperado));
        turno.setCajeroCierre(cajeroCierre != null && !cajeroCierre.isBlank() ? cajeroCierre : "SISTEMA");
        turno.setEstado("CERRADA");

        CajaTurno cerrado = cajaTurnoRepo.save(turno);
        if (conteo != null) {
            // Una fila por denominación contada, de mayor a menor
            java.util.stream.Stream.concat(CajaService.BILLETES.stream(), CajaService.MONEDAS.stream())
                    .sorted(java.util.Comparator.reverseOrder())
                    .forEach(den -> {
                        Integer c = conteo.get(den);
                        int cantidad = c != null ? c : 0;
                        if (cantidad > 0) {
                            BigDecimal valor = BigDecimal.valueOf(den).setScale(2);
                            DesgloseCaja fila = new DesgloseCaja(null, valor, cantidad,
                                    valor.multiply(BigDecimal.valueOf(cantidad)));
                            fila.setCajaTurno(cerrado);
                            desgloseCajaRepository.save(fila);
                        }
                    });
        }
        return cerrado;
    }

    /**
     * Clasifica los movimientos del turno. Convención: monto positivo = entra
     * efectivo a la gaveta, negativo = sale. Las operaciones con tarjeta se
     * guardan siempre en positivo y se interpretan según su tipo.
     */
    private ResumenCajaDTO calcularResumen(CajaTurno turno) {
        BigDecimal ventasEfectivo = BigDecimal.ZERO;
        BigDecimal cobrosDelivery = BigDecimal.ZERO;
        BigDecimal cobrosCxc = BigDecimal.ZERO;
        BigDecimal fondoExtra = BigDecimal.ZERO;
        BigDecimal pagosProveedores = BigDecimal.ZERO;
        BigDecimal reembolsosProveedores = BigDecimal.ZERO;
        BigDecimal anulacionesPagos = BigDecimal.ZERO;
        BigDecimal devolucionesVentas = BigDecimal.ZERO;
        BigDecimal anulacionesVentas = BigDecimal.ZERO;
        BigDecimal otros = BigDecimal.ZERO;
        BigDecimal avances = BigDecimal.ZERO;
        BigDecimal tarjeta = BigDecimal.ZERO;
        BigDecimal depositosDevueltos = BigDecimal.ZERO;
        BigDecimal transferencia = BigDecimal.ZERO;
        BigDecimal cheque = BigDecimal.ZERO;

        for (MovimientosCaja m : movimientoCajaRepository.findByCajaTurno(turno)) {
            BigDecimal monto = m.getMonto() != null ? m.getMonto() : BigDecimal.ZERO;
            String tipo = m.getTipo() != null ? m.getTipo() : "";
            String desc = m.getDescripcion() != null ? m.getDescripcion() : "";

            // Tarjeta y transferencia (ventas, abonos, datáfono): referencia, no tocan la gaveta
            int signoTarjeta = CajaService.signoTarjeta(tipo);
            int signoTransferencia = CajaService.signoTransferencia(tipo);
            if (signoTarjeta != 0) {
                tarjeta = tarjeta.add(monto.abs().multiply(BigDecimal.valueOf(signoTarjeta)));
                continue;
            }
            if (signoTransferencia != 0) {
                transferencia = transferencia.add(monto.abs().multiply(BigDecimal.valueOf(signoTransferencia)));
                continue;
            }
            int signoCheque = CajaService.signoCheque(tipo);
            if (signoCheque != 0) {
                cheque = cheque.add(monto.abs().multiply(BigDecimal.valueOf(signoCheque)));
                continue;
            }

            switch (tipo) {
                case "POS_" + TARJETA_AVANCE -> {
                    // Se cobra a la tarjeta y se entrega efectivo de la gaveta
                    tarjeta = tarjeta.add(monto.abs());
                    avances = avances.subtract(monto.abs());
                }
                // --- Efectivo (monto con signo) ---
                case "POS_" + TIPO_DEVOLUCION_DEPOSITO ->
                    depositosDevueltos = depositosDevueltos.subtract(monto.abs());
                case "POS_" + TIPO_VENTA ->
                    ventasEfectivo = ventasEfectivo.add(monto);
                // Línea propia: restada de las ventas, la venta y su anulación no se veían
                case "POS_" + TIPO_ANULACION_VENTA ->
                    anulacionesVentas = anulacionesVentas.subtract(monto.abs());
                // Línea propia: restada de las ventas no se veía en el cierre
                case "POS_" + TIPO_DEVOLUCION ->
                    devolucionesVentas = devolucionesVentas.subtract(monto.abs());
                case "POS_" + TIPO_DELIVERY ->
                    cobrosDelivery = cobrosDelivery.add(monto);
                case "POS_" + TIPO_ANULACION_DELIVERY ->
                    cobrosDelivery = cobrosDelivery.subtract(monto.abs());
                case "POS_" + TIPO_ABONO_MOTORISTA ->
                    cobrosDelivery = cobrosDelivery.add(monto.abs());
                case "POS_" + TIPO_COBRO_CXC ->
                    cobrosCxc = cobrosCxc.add(monto);
                case "POS_" + TIPO_ANULACION_COBRO_CXC ->
                    cobrosCxc = cobrosCxc.subtract(monto.abs());
                case "POS_" + TIPO_FONDO_EXTRA ->
                    fondoExtra = fondoExtra.add(monto.abs());
                case "POS_" + TIPO_PAGO_PROVEEDOR ->
                    pagosProveedores = pagosProveedores.subtract(monto.abs());
                // Línea propia: si se restara de los pagos, el pago y su anulación se verían como 0
                case "POS_" + TIPO_ANULACION_PAGO_PROVEEDOR ->
                    anulacionesPagos = anulacionesPagos.add(monto.abs());
                // Reembolso de proveedor por devolución: línea propia (entra efectivo)
                case "POS_" + TIPO_REEMBOLSO_PROVEEDOR ->
                    reembolsosProveedores = reembolsosProveedores.add(monto.abs());
                case "POS_" + TIPO_ANULACION_REEMBOLSO_PROVEEDOR ->
                    reembolsosProveedores = reembolsosProveedores.subtract(monto.abs());
                // --- Movimientos manuales de caja chica ---
                case "RETIRO", "GASTO_MENOR" ->
                    otros = otros.subtract(monto.abs());
                case "INGRESO_EXTRA" ->
                    otros = otros.add(monto.abs());
                default -> {
                    // Registros anteriores a esta convención (tipo = nombre del
                    // tipo de venta o condición de pago). Los egresos a
                    // proveedores se guardaban en positivo.
                    if (desc.startsWith("Egreso por compra") || "POS_SALIDA DE DINERO".equals(tipo)) {
                        pagosProveedores = pagosProveedores.subtract(monto.abs());
                    } else if (desc.startsWith("Liquidación delivery")) {
                        cobrosDelivery = cobrosDelivery.add(monto);
                    } else if (tipo.startsWith("POS_")) {
                        ventasEfectivo = ventasEfectivo.add(monto);
                    } else {
                        otros = otros.add(monto);
                    }
                }
            }
        }

        BigDecimal fondo = turno.getMontoApertura() != null ? turno.getMontoApertura() : BigDecimal.ZERO;
        return new ResumenCajaDTO(fondo, fondoExtra, ventasEfectivo, cobrosDelivery, cobrosCxc, pagosProveedores, otros, avances, tarjeta,
                depositosDevueltos, transferencia, cheque).conReembolsosProveedores(reembolsosProveedores)
                .conAnulacionesPagosProveedores(anulacionesPagos).conDevolucionesVentas(devolucionesVentas)
                .conAnulacionesVentas(anulacionesVentas);
    }
}
