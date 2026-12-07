/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.modelo.ArticuloEmpaque;
import com.maxsoft.application.repo.ArticuloEmpaqueRepo;

import com.maxsoft.application.servicio.interfaces.inventario.ArticuloEmpaqueService;
import com.maxsoft.application.util.CodigoBarraUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;

import java.util.Date;
import java.util.List;
import java.util.Optional;

@Service
@Transactional
public class ArticuloEmpaqueServiceImpl implements ArticuloEmpaqueService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    /** Quien está conectado (o SISTEMA): reemplaza los "Admin" de relleno. */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.UsuarioActual usuarioActual;

    private final ArticuloEmpaqueRepo repo;

    @Autowired
    public ArticuloEmpaqueServiceImpl(ArticuloEmpaqueRepo repository) {
        this.repo = repository;
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticuloEmpaque> getPorArticulo(Integer codArticulo) {
        return repo.findByArticuloCodigoAndEstadoTrue(codArticulo);
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticuloEmpaque> getPorArticuloTodas(Integer codArticulo) {
        return repo.findByArticuloCodigo(codArticulo);
    }

    @Override
    @Transactional(readOnly = true)
    public boolean enUso(Integer codigo) {
        return codigo != null && repo.enUso(codigo) > 0;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ArticuloEmpaque> getPorCodigoBarra(String codigoBarra) {
        return repo.findByCodigoBarra(codigoBarra);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ArticuloEmpaque> getEmpaqueBase(Integer codArticulo) {
        return repo.findByArticuloCodigoAndEsEmpaqueBaseTrue(codArticulo);
    }

    @Override
    public ArticuloEmpaque guardar(ArticuloEmpaque empaque) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR);

        if (empaque.getArticulo() == null || empaque.getUnidadEmpaque() == null) {
            throw new IllegalArgumentException("El artículo y la unidad de empaque son obligatorios.");
        }
        if (empaque.getCodigo() == null) {
            empaque.setFechaCreacion(new Date());
            empaque.setCreadoPor(usuarioActual.nombre(null));
        }
        return repo.save(empaque);
    }

    @Override
    public void guardarLista(List<ArticuloEmpaque> empaques, String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR);
        for (ArticuloEmpaque emp : empaques) {
            guardar(emp);
        }
    }

    @Override
    public void eliminar(Integer codigo) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR);
        repo.deleteById(codigo);
    }

    @Override
    public List<ArticuloEmpaque> getArticuloEmpaqueParaVenta() {
        return repo.getArticuloEmpaqueParaVenta();
    }

    @Override
    @org.springframework.transaction.annotation.Transactional(readOnly = true)
    public java.util.Map<Integer, Long> vecesVendidoUltimosDias(int dias) {
        java.util.Map<Integer, Long> veces = new java.util.HashMap<>();
        for (Object[] fila : repo.contarVentasPorEmpaqueDesde(java.time.LocalDate.now().minusDays(dias))) {
            veces.put(((Number) fila[0]).intValue(), ((Number) fila[1]).longValue());
        }
        return veces;
    }

    @Override
    public List<ArticuloEmpaque> buscarPorDescripcionEfectivo(String filtro) {

        // Si el filtro viene vacío (el usuario no ha escrito nada), limpiamos espacios
        String textoBuscar = (filtro == null) ? "" : filtro.trim();

        // Ejecuta la búsqueda indexada en la base de datos SQL
        return repo.buscarPorDescripcionEfectivo(textoBuscar);
    }

// ... dentro de tu clase ArticuloEmpaqueService
    @Transactional
    @Override
    public void actualizarCodigoBarra(Integer empaqueId, String nuevoCodigo) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_ARTICULOS_EDITAR);
        if (empaqueId == null || nuevoCodigo == null || nuevoCodigo.trim().isEmpty()) {
            throw new IllegalArgumentException("El ID del empaque o el nuevo código no pueden estar vacíos");
        }

        // Ejecuta el UPDATE en SQL
        int filasAfectadas = repo.modificarCodigoBarraDirecto(empaqueId, nuevoCodigo.trim());

        if (filasAfectadas == 0) {
            throw new RuntimeException("No se encontró el empaque con el ID especificado para actualizar el código");
        }
    }

    @Override
    @Transactional(readOnly = true)
    public List<ArticuloEmpaque> listarTodos() {
        return repo.listarConArticulo();
    }

    @Override
    @Transactional
    public String asignarCodigoInterno(Integer empaqueId) {
        if (empaqueId == null || !repo.existsById(empaqueId)) {
            throw new IllegalArgumentException("No existe la presentación #" + empaqueId);
        }
        // 200 + código del empaque: único por empaque. Si alguien ya digitó ese
        // número a mano en otro empaque, se prueba con el siguiente prefijo.
        for (int prefijo = CodigoBarraUtil.PREFIJO_INTERNO_MIN; prefijo <= CodigoBarraUtil.PREFIJO_INTERNO_MAX; prefijo++) {
            String codigo = CodigoBarraUtil.codigoInterno(prefijo, empaqueId);
            if (!repo.existsByCodigoBarra(codigo)) {
                repo.modificarCodigoBarraDirecto(empaqueId, codigo);
                return codigo;
            }
        }
        throw new IllegalStateException("No hay un código interno libre para la presentación #" + empaqueId);
    }

    @Override
    public List<ArticuloEmpaque> buscarPorDescripcionEfectivoPaginado(String filtro, int offset, int limit) {
        // Vaadin maneja filas (offset), Spring maneja número de páginas. 
        // Dividimos el offset entre el límite por página para saber el número de página actual.
        int numeroPagina = offset / limit;

        Pageable pageable = PageRequest.of(numeroPagina, limit);

        // Llamamos al repositorio pasándole el filtro y la paginación
        return repo.buscarPorFiltro(filtro, pageable).getContent();

    }
}