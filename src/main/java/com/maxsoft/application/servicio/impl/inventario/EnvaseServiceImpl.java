package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.enums.TipoMovimientoEnvase;
import com.maxsoft.application.modelo.Envase;
import com.maxsoft.application.modelo.MovimientoEnvase;
import com.maxsoft.application.repo.EnvaseRepo;
import com.maxsoft.application.repo.MovimientoEnvaseRepo;
import com.maxsoft.application.servicio.interfaces.inventario.EnvaseService;
import com.maxsoft.application.util.EnvaseUtil;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class EnvaseServiceImpl implements EnvaseService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    private final EnvaseRepo repo;
    private final MovimientoEnvaseRepo movimientoRepo;
    private final com.maxsoft.application.servicio.interfaces.venta.CajaService cajaService;
    private final com.maxsoft.application.repo.EnvaseFiadoRepo fiadoRepo;

    public EnvaseServiceImpl(EnvaseRepo repo, MovimientoEnvaseRepo movimientoRepo,
            com.maxsoft.application.servicio.interfaces.venta.CajaService cajaService,
            com.maxsoft.application.repo.EnvaseFiadoRepo fiadoRepo) {
        this.repo = repo;
        this.movimientoRepo = movimientoRepo;
        this.cajaService = cajaService;
        this.fiadoRepo = fiadoRepo;
    }

    // ---------------------------------------------------------------
    // Envases fiados
    // ---------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public List<DeudaEnvase> deudas() {
        List<DeudaEnvase> lista = new java.util.ArrayList<>();
        for (Object[] f : fiadoRepo.deudas()) {
            lista.add(new DeudaEnvase(((Number) f[0]).intValue(), (String) f[1], ((Number) f[2]).intValue(),
                    (String) f[3], ((Number) f[4]).intValue()));
        }
        return lista;
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, Integer> deudaDeCliente(Integer cliente) {
        Map<Integer, Integer> m = new java.util.LinkedHashMap<>();
        if (cliente == null) {
            return m;
        }
        for (DeudaEnvase d : deudas()) {
            if (cliente.equals(d.cliente())) {
                m.put(d.envase(), d.cantidad());
            }
        }
        return m;
    }

    /** Agrega al kardex de fiados; bloquea el envase para que el saldo no se cruce. */
    private void moverFiado(Integer cliente, Integer envase, int cantidad, Integer factura, String comentario,
            String usuario) {
        repo.bloquear(envase).orElseThrow(() -> new IllegalArgumentException("El envase no existe."));
        long saldo = fiadoRepo.saldo(cliente, envase) + cantidad;
        if (saldo < 0) {
            throw new IllegalArgumentException("El cliente solo debe " + (saldo - cantidad) + ".");
        }
        fiadoRepo.save(new com.maxsoft.application.modelo.EnvaseFiado(cliente, envase, cantidad, (int) saldo,
                factura, comentario, usuario));
    }

    @Override
    @Transactional
    public void fiarEnvases(Integer cliente, Integer factura, Map<Integer, Integer> cantidades, String usuario) {
        if (cantidades == null || cantidades.isEmpty()) {
            return;
        }
        if (cliente == null) {
            throw new IllegalArgumentException("Para fiar envases la venta debe tener cliente.");
        }
        cantidades.forEach((envase, cantidad) -> {
            if (cantidad != null && cantidad > 0) {
                moverFiado(cliente, envase, cantidad, factura, "Venta #" + factura, usuario);
            }
        });
    }

    @Override
    @Transactional
    public void revertirFiadoDeVenta(Integer factura, String usuario) {
        // Neto por cliente y envase de lo que se fió en la venta
        Map<java.util.List<Integer>, Integer> neto = new java.util.LinkedHashMap<>();
        for (com.maxsoft.application.modelo.EnvaseFiado f : fiadoRepo.findByFactura(factura)) {
            neto.merge(java.util.List.of(f.getCliente(), f.getEnvase()), f.getCantidad(), Integer::sum);
        }
        neto.forEach((clave, cantidad) -> {
            if (cantidad <= 0) {
                return;
            }
            Integer cliente = clave.get(0);
            Integer envase = clave.get(1);
            repo.bloquear(envase);
            // Si ya devolvió parte, solo se quita lo que aún debe (lo devuelto ya está en el colmado)
            int quitar = (int) Math.min(cantidad, Math.max(0, fiadoRepo.saldo(cliente, envase)));
            if (quitar > 0) {
                moverFiado(cliente, envase, -quitar, factura, "Anulación de la venta #" + factura, usuario);
            }
        });
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public void recibirVaciosFiados(Integer cliente, Map<Integer, Integer> cantidades, String usuario) {
        if (cliente == null) {
            throw new IllegalArgumentException("Seleccione el cliente.");
        }
        String nombreCliente = deudas().stream()
                .filter(d -> cliente.equals(d.cliente()))
                .map(DeudaEnvase::nombreCliente)
                .findFirst()
                .orElse("Cliente #" + cliente);
        boolean alguno = false;
        if (cantidades != null) {
            for (Map.Entry<Integer, Integer> c : cantidades.entrySet()) {
                if (c.getValue() == null || c.getValue() <= 0) {
                    continue;
                }
                alguno = true;
                String nombre = repo.findById(c.getKey()).map(Envase::getNombre).orElse("envase");
                try {
                    moverFiado(cliente, c.getKey(), -c.getValue(), null, "Devolvió " + c.getValue(), usuario);
                } catch (IllegalArgumentException ex) {
                    throw new IllegalArgumentException(nombre + ": " + ex.getMessage());
                }
                registrar(c.getKey(), TipoMovimientoEnvase.DEVUELTO_FIADO, c.getValue(),
                        nombreCliente + " devolvió lo fiado", usuario, null);
            }
        }
        if (!alguno) {
            throw new IllegalArgumentException("Indique cuántos vacíos trae el cliente.");
        }
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal recibirVaciosConDevolucion(Map<Integer, Integer> cantidades, String usuario) {

        Map<Envase, Integer> recibidos = new java.util.LinkedHashMap<>();
        BigDecimal total = BigDecimal.ZERO;
        if (cantidades != null) {
            for (Map.Entry<Integer, Integer> c : cantidades.entrySet()) {
                if (c.getValue() == null || c.getValue() <= 0) {
                    continue;
                }
                Envase e = repo.findById(c.getKey())
                        .orElseThrow(() -> new IllegalArgumentException("El envase no existe."));
                recibidos.put(e, c.getValue());
                total = total.add(EnvaseUtil.valor(c.getValue(), e.getDeposito()));
            }
        }
        if (recibidos.isEmpty()) {
            throw new IllegalArgumentException("Indique cuántos vacíos trae el cliente.");
        }
        total = total.setScale(2, java.math.RoundingMode.HALF_UP);

        com.maxsoft.application.modelo.CajaTurno turno = cajaService.obtenerCajaAbierta()
                .orElseThrow(() -> new IllegalStateException("Debe abrir una caja para devolver el depósito."));
        cajaService.exigirVigente(turno);
        if (total.signum() > 0) {
            cajaService.validarEfectivoDisponible(turno.getId().intValue(), total, "devolver el depósito de envases");
        }

        StringBuilder detalle = new StringBuilder();
        for (Map.Entry<Envase, Integer> r : recibidos.entrySet()) {
            Envase e = r.getKey();
            BigDecimal monto = EnvaseUtil.valor(r.getValue(), e.getDeposito());
            registrar(e.getCodigo(), TipoMovimientoEnvase.DEPOSITO_DEVUELTO, r.getValue(),
                    "Se devolvió " + String.format("RD$ %,.2f", monto) + " de depósito", usuario, null);
            if (detalle.length() > 0) {
                detalle.append(", ");
            }
            detalle.append(r.getValue()).append(' ').append(e.getNombre());
        }

        if (total.signum() > 0) {
            cajaService.registrarMovimientoPos(turno.getId().intValue(),
                    com.maxsoft.application.servicio.interfaces.venta.CajaService.TIPO_DEVOLUCION_DEPOSITO,
                    total.negate(), "Devolución de depósito: " + detalle, usuario);
        }
        return total;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Envase> listar() {
        return repo.findAllByOrderByNombre();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Envase> activos() {
        return repo.findByEstadoTrueOrderByNombre();
    }

    @Override
    @Transactional
    public Envase guardar(Envase datos) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_ENVASES);

        String nombre = datos.getNombre() == null ? "" : datos.getNombre().trim();
        if (nombre.isEmpty()) {
            throw new IllegalArgumentException("El envase necesita un nombre.");
        }
        BigDecimal deposito = datos.getDeposito() != null ? datos.getDeposito() : BigDecimal.ZERO;
        if (deposito.signum() < 0) {
            throw new IllegalArgumentException("El depósito no puede ser negativo.");
        }
        boolean repetido = datos.getCodigo() == null
                ? repo.existsByNombreIgnoreCase(nombre)
                : repo.existsByNombreIgnoreCaseAndCodigoNot(nombre, datos.getCodigo());
        if (repetido) {
            throw new IllegalArgumentException("Ya existe un envase llamado '" + nombre + "'.");
        }

        // Los vacíos solo los cambian los movimientos: se conserva lo de la BD
        Envase e = datos.getCodigo() != null
                ? repo.findById(datos.getCodigo()).orElseThrow(() -> new IllegalArgumentException("El envase no existe."))
                : new Envase();
        if (datos.getUnidadesPorCaja() < 1) {
            throw new IllegalArgumentException("Las unidades por caja deben ser 1 o más.");
        }
        e.setNombre(nombre);
        e.setDeposito(deposito);
        e.setUnidadesPorCaja(datos.getUnidadesPorCaja());
        e.setEstado(datos.isEstado());
        Envase guardado = repo.save(e);

        // Lo que cobra el POS sale del artículo de depósito
        if (guardado.getArticuloDeposito() != null) {
            repo.actualizarPrecioArticulo(guardado.getArticuloDeposito(), deposito);
            repo.actualizarPrecioEmpaques(guardado.getArticuloDeposito(), deposito);
        }
        return guardado;
    }

    @Override
    @Transactional
    public MovimientoEnvase mover(Integer envase, TipoMovimientoEnvase tipo, int cantidad, String comentario,
            String usuario) {
        return registrar(envase, tipo, cantidad, comentario, usuario, null);
    }

    private MovimientoEnvase registrar(Integer envase, TipoMovimientoEnvase tipo, int cantidad, String comentario,
            String usuario, Integer factura) {

        if (cantidad == 0) {
            throw new IllegalArgumentException("La cantidad no puede ser cero.");
        }
        Envase e = repo.bloquear(envase).orElseThrow(() -> new IllegalArgumentException("El envase no existe."));
        int saldo = EnvaseUtil.nuevoSaldo(e.getExistenciaVacios(), cantidad);
        e.setExistenciaVacios(saldo);
        MovimientoEnvase m = new MovimientoEnvase(e, LocalDateTime.now(), tipo, cantidad, saldo, comentario, usuario);
        m.setFactura(factura);
        return movimientoRepo.save(m);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, Integer> envasesDeArticulos(java.util.Collection<Integer> articulos) {
        Map<Integer, Integer> m = new HashMap<>();
        if (articulos == null || articulos.isEmpty()) {
            return m;
        }
        for (Object[] fila : repo.envasesDeArticulos(articulos)) {
            m.put(((Number) fila[0]).intValue(), ((Number) fila[1]).intValue());
        }
        return m;
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Set<Integer> articulosDeposito() {
        return new java.util.HashSet<>(repo.articulosDeposito());
    }

    @Override
    @Transactional
    public void registrarVaciosDeVenta(Integer factura, Map<Integer, Integer> traidos, String usuario) {
        if (traidos == null) {
            return;
        }
        traidos.forEach((envase, cantidad) -> {
            if (cantidad != null && cantidad > 0) {
                registrar(envase, TipoMovimientoEnvase.DEVUELTO_CLIENTE, cantidad,
                        "Venta #" + factura, usuario, factura);
            }
        });
    }

    @Override
    @Transactional
    public void revertirVaciosDeVenta(Integer factura, String usuario) {
        revertirDeFactura(factura, TipoMovimientoEnvase.ANULACION_VENTA, "Anulación de la venta #" + factura,
                "la venta #" + factura, usuario);
    }

    /** Saca otra vez lo que quedó neto de vacíos ligados a la factura. */
    private void revertirDeFactura(Integer factura, TipoMovimientoEnvase tipo, String comentario, String queSeAnula,
            String usuario) {

        // Lo que quedó neto por envase (entradas de la venta menos reversos previos)
        Map<Integer, Integer> neto = netoDeFactura(factura);
        Map<Integer, String> nombres = new HashMap<>();
        for (MovimientoEnvase m : movimientoRepo.deFactura(factura)) {
            nombres.put(m.getEnvase().getCodigo(), m.getEnvase().getNombre());
        }
        neto.forEach((envase, cantidad) -> {
            if (cantidad <= 0) {
                return;
            }
            try {
                registrar(envase, tipo, -cantidad, comentario, usuario, factura);
            } catch (IllegalArgumentException ex) {
                throw new IllegalStateException("No se puede anular " + queSeAnula + ": entraron " + cantidad
                        + " vacíos de " + nombres.get(envase) + " que ya no están en el colmado ("
                        + ex.getMessage() + ") Corrija primero la existencia de vacíos.");
            }
        });
    }

    private Map<Integer, Integer> netoDeFactura(Integer factura) {
        Map<Integer, Integer> neto = new java.util.LinkedHashMap<>();
        for (MovimientoEnvase m : movimientoRepo.deFactura(factura)) {
            neto.merge(m.getEnvase().getCodigo(), m.getCantidad(), Integer::sum);
        }
        return neto;
    }

    // ---------------------------------------------------------------
    // Delivery
    // ---------------------------------------------------------------

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, Map<Integer, Integer>> vaciosPorRecibir(java.util.Collection<Integer> facturas) {
        Map<Integer, Map<Integer, Integer>> resultado = new java.util.LinkedHashMap<>();
        if (facturas == null || facturas.isEmpty()) {
            return resultado;
        }
        Map<Integer, Envase> envases = new HashMap<>();
        repo.findAll().forEach(e -> envases.put(e.getCodigo(), e));

        Map<List<Integer>, Integer> depositos = new HashMap<>();
        for (Object[] f : repo.depositosCobrados(facturas)) {
            depositos.put(List.of(((Number) f[0]).intValue(), ((Number) f[1]).intValue()),
                    new BigDecimal(f[2].toString()).setScale(0, java.math.RoundingMode.DOWN).intValue());
        }
        for (Object[] f : repo.unidadesConEnvase(facturas)) {
            Integer factura = ((Number) f[0]).intValue();
            Envase e = envases.get(((Number) f[1]).intValue());
            if (e == null) {
                continue;
            }
            int unidades = new BigDecimal(f[2].toString()).setScale(0, java.math.RoundingMode.DOWN).intValue();
            int llevados = EnvaseUtil.envasesLlevados(unidades, e.getUnidadesPorCaja());
            int yaEntraron = netoDeFactura(factura).getOrDefault(e.getCodigo(), 0);
            int faltan = llevados - depositos.getOrDefault(List.of(factura, e.getCodigo()), 0) - yaEntraron;
            if (faltan > 0) {
                resultado.computeIfAbsent(factura, k -> new java.util.LinkedHashMap<>()).put(e.getCodigo(), faltan);
            }
        }
        return resultado;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public BigDecimal recibirVaciosDeMotorista(java.util.Collection<Integer> facturas, Map<Integer, Integer> entregados,
            String motorista, String usuario) {

        Map<Integer, Map<Integer, Integer>> porRecibir = vaciosPorRecibir(facturas);
        Map<Integer, Integer> traidos = new HashMap<>();
        if (entregados != null) {
            entregados.forEach((envase, cantidad) -> {
                if (cantidad != null && cantidad > 0) {
                    traidos.put(envase, cantidad);
                }
            });
        }

        // No puede traer más de los que debía traer
        Map<Integer, Integer> esperados = new HashMap<>();
        porRecibir.values().forEach(m -> m.forEach((envase, n) -> esperados.merge(envase, n, Integer::sum)));
        for (Map.Entry<Integer, Integer> t : traidos.entrySet()) {
            int esperado = esperados.getOrDefault(t.getKey(), 0);
            if (t.getValue() > esperado) {
                String nombre = repo.findById(t.getKey()).map(Envase::getNombre).orElse("envase");
                throw new IllegalArgumentException("El motorista debía traer " + esperado + " de " + nombre
                        + " y se indicaron " + t.getValue() + ". Los demás recíbalos con \"Recibir vacíos\".");
            }
        }

        // Se reparten por factura en orden; lo que no alcanza se cobra de depósito
        BigDecimal deposito = BigDecimal.ZERO;
        for (Map.Entry<Integer, Map<Integer, Integer>> f : porRecibir.entrySet()) {
            Integer factura = f.getKey();
            for (Map.Entry<Integer, Integer> d : f.getValue().entrySet()) {
                Integer envase = d.getKey();
                int disponible = traidos.getOrDefault(envase, 0);
                int entra = Math.min(disponible, d.getValue());
                if (entra > 0) {
                    registrar(envase, TipoMovimientoEnvase.ENTREGADO_MOTORISTA, entra,
                            "Delivery #" + factura + (motorista != null ? " · " + motorista : ""), usuario, factura);
                    traidos.put(envase, disponible - entra);
                }
                int faltan = d.getValue() - entra;
                if (faltan > 0) {
                    Envase e = repo.findById(envase).orElseThrow();
                    deposito = deposito.add(EnvaseUtil.valor(faltan, e.getDeposito()));
                }
            }
        }
        return deposito.setScale(2, java.math.RoundingMode.HALF_UP);
    }

    @Override
    @Transactional
    public void revertirVaciosDeLiquidacion(java.util.Collection<Integer> facturas, Integer liquidacion,
            String usuario) {
        if (facturas == null) {
            return;
        }
        for (Integer factura : facturas) {
            revertirDeFactura(factura, TipoMovimientoEnvase.ANULA_LIQUIDACION,
                    "Anulación de la liquidación #" + liquidacion + " (delivery #" + factura + ")",
                    "la liquidación #" + liquidacion, usuario);
        }
    }

    @Override
    @Transactional
    public void entregarVaciosAProveedor(Integer recepcion, Map<Integer, Integer> cantidades, String proveedor,
            String usuario) {
        if (cantidades == null) {
            return;
        }
        cantidades.forEach((envase, cantidad) -> {
            if (cantidad == null || cantidad <= 0) {
                return;
            }
            String nombre = repo.findById(envase).map(Envase::getNombre).orElse("envase");
            try {
                MovimientoEnvase m = registrar(envase, TipoMovimientoEnvase.ENTREGADO_PROVEEDOR, -cantidad,
                        "Recepción #" + recepcion + (proveedor != null ? " · " + proveedor : ""), usuario, null);
                m.setRecepcion(recepcion);
            } catch (IllegalArgumentException ex) {
                throw new IllegalArgumentException("Vacíos de " + nombre + ": " + ex.getMessage());
            }
        });
    }

    @Override
    @Transactional
    public void revertirVaciosDeRecepcion(Integer recepcion, String usuario) {
        Map<Integer, Integer> neto = new java.util.LinkedHashMap<>();
        for (MovimientoEnvase m : movimientoRepo.deRecepcion(recepcion)) {
            neto.merge(m.getEnvase().getCodigo(), m.getCantidad(), Integer::sum);
        }
        neto.forEach((envase, cantidad) -> {
            if (cantidad < 0) {
                MovimientoEnvase m = registrar(envase, TipoMovimientoEnvase.ANULACION_RECEPCION, -cantidad,
                        "Anulación de la recepción #" + recepcion, usuario, null);
                m.setRecepcion(recepcion);
            }
        });
    }

    @Override
    @Transactional
    public MovimientoEnvase contar(Integer envase, int contado, String comentario, String usuario) {

        Envase e = repo.bloquear(envase).orElseThrow(() -> new IllegalArgumentException("El envase no existe."));
        int diferencia = EnvaseUtil.diferenciaConteo(e.getExistenciaVacios(), contado);
        if (diferencia == 0) {
            return null;
        }
        e.setExistenciaVacios(contado);
        return movimientoRepo.save(new MovimientoEnvase(e, LocalDateTime.now(), TipoMovimientoEnvase.CONTEO,
                diferencia, contado, comentario, usuario));
    }

    @Override
    @Transactional(readOnly = true)
    public List<MovimientoEnvase> movimientos(Integer envase) {
        return movimientoRepo.deEnvase(envase);
    }

    @Override
    @Transactional(readOnly = true)
    public Map<Integer, Long> articulosPorEnvase() {
        Map<Integer, Long> m = new HashMap<>();
        for (Object[] fila : repo.articulosPorEnvase()) {
            m.put(((Number) fila[0]).intValue(), ((Number) fila[1]).longValue());
        }
        return m;
    }
}
