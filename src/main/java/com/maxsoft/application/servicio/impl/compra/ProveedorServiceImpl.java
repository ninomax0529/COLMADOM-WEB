/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.compra;

import com.maxsoft.application.modelo.Proveedor;
import com.maxsoft.application.repo.ProveedorRepo;
import com.maxsoft.application.servicio.interfaces.compra.ProveedorService;
import java.util.List;
import java.util.Optional;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class ProveedorServiceImpl implements ProveedorService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    @Autowired
    ProveedorRepo repo;

    @Override
    public List<Proveedor> getLista() {
        return repo.findAll();
    }

    @Override
    public List<Proveedor> buscarPorNombre(String nombre) {
       return repo.findByNombre(nombre);
    }

    @Override
    public Optional<Proveedor> buscarPorCodigo(Integer codigo) {
      return repo.findById(codigo);
    }

    @Override
    public Optional<Proveedor> buscarPorRnc(String rnc) {
       return repo.findByRnc(rnc);
    }

    @Override
    public Proveedor guardar(Proveedor proveedor) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.COMPRA_PROVEEDORES);

        String problema = ProveedorService.problema(proveedor);
        if (problema != null) {
            throw new IllegalArgumentException(problema);
        }
        proveedor.setNombre(proveedor.getNombre().trim());
        proveedor.setRnc(ProveedorService.normalizarRnc(proveedor.getRnc()));
        if (proveedor.getRnc() != null && repo.contarOtrosConRnc(proveedor.getRnc(), proveedor.getCodigo()) > 0) {
            throw new IllegalArgumentException("Ya hay otro suplidor con el RNC/cédula " + proveedor.getRnc() + ".");
        }
        if (proveedor.getEmail() != null) {
            proveedor.setEmail(proveedor.getEmail().isBlank() ? null : proveedor.getEmail().trim());
        }
        if (proveedor.getHabilitado() == null) {
            proveedor.setHabilitado(Boolean.TRUE);
        }

        // La fecha de creación y quién lo creó solo se ponen la primera vez
        java.util.Date ahora = new java.util.Date();
        if (proveedor.getCodigo() == null) {
            proveedor.setFechaCracion(ahora);
            proveedor.setCreadoPor(usuarioActual.nombre(null));
        } else if (proveedor.getFechaCracion() == null) {
            // Guardado antes sin fecha: se conserva la de la BD si la tiene
            repo.findById(proveedor.getCodigo()).map(Proveedor::getFechaCracion).ifPresent(proveedor::setFechaCracion);
        }
        proveedor.setFechaActualizacion(ahora);
        return repo.save(proveedor);
    }

    @Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    @Autowired
    com.maxsoft.application.repo.TipoSuplidorRepo tipoSuplidorRepo;

    @Override
    public List<com.maxsoft.application.modelo.TipoSuplidor> tiposSuplidor() {
        return tipoSuplidorRepo.findAllByOrderByCodigoAsc();
    }

    @Override
    public java.util.Map<Integer, Resumen> resumen() {
        java.util.Map<Integer, Long> articulos = new java.util.HashMap<>();
        for (Object[] f : repo.articulosPorProveedor()) {
            articulos.put(((Number) f[0]).intValue(), ((Number) f[1]).longValue());
        }
        java.util.Map<Integer, java.math.BigDecimal> deuda = new java.util.HashMap<>();
        for (Object[] f : repo.deudaPorProveedor()) {
            deuda.put(((Number) f[0]).intValue(), new java.math.BigDecimal(f[1].toString()));
        }
        java.util.Map<Integer, Resumen> r = new java.util.HashMap<>();
        java.util.Set<Integer> codigos = new java.util.HashSet<>(articulos.keySet());
        codigos.addAll(deuda.keySet());
        for (Integer c : codigos) {
            r.put(c, new Resumen(articulos.getOrDefault(c, 0L), deuda.getOrDefault(c, java.math.BigDecimal.ZERO)));
        }
        return r;
    }

    @Override
    @org.springframework.transaction.annotation.Transactional
    public void cambiarHabilitado(Integer codigo, boolean habilitado) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.COMPRA_PROVEEDORES);
        Proveedor p = repo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("El suplidor " + codigo + " no existe."));
        p.setHabilitado(habilitado);
        p.setFechaActualizacion(new java.util.Date());
        repo.save(p);
    }

    @Autowired
    com.maxsoft.application.repo.PlazoRepo plazoRepo;

    @Override
    public List<com.maxsoft.application.modelo.Plazo> plazos() {
        return plazoRepo.findAllByOrderByDiasAscCodigoAsc();
    }

}
