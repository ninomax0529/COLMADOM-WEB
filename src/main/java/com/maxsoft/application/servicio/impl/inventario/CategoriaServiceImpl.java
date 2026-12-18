package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.modelo.Categoria;
import com.maxsoft.application.repo.CategoriaRepo;
import com.maxsoft.application.servicio.interfaces.inventario.CategoriaService;
import java.util.Comparator;
import java.util.Date;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoriaServiceImpl implements CategoriaService {

    private final CategoriaRepo categoriaRepo;
    private final com.maxsoft.application.repo.ArticuloRepo articuloRepo;

    public CategoriaServiceImpl(CategoriaRepo categoriaRepo, com.maxsoft.application.repo.ArticuloRepo articuloRepo) {
        this.categoriaRepo = categoriaRepo;
        this.articuloRepo = articuloRepo;
    }

    @Override
    @Transactional(readOnly = true)
    public java.util.Map<Integer, Long> articulosPorCategoria() {
        java.util.Map<Integer, Long> m = new java.util.HashMap<>();
        for (Object[] fila : articuloRepo.contarPorCategoria()) {
            m.put(((Number) fila[0]).intValue(), ((Number) fila[1]).longValue());
        }
        return m;
    }

    @Override
    @Transactional
    public Categoria guardar(Integer codigo, String nombre, boolean habilitada, String usuario) {
        String limpio = limpiarNombre(nombre);
        boolean repetido = categoriaRepo.findAll().stream()
                .anyMatch(c -> c.getNombre() != null && c.getNombre().equalsIgnoreCase(limpio)
                && !c.getCodigo().equals(codigo));
        if (repetido) {
            throw new IllegalArgumentException("Ya existe una categoría llamada \"" + limpio + "\".");
        }
        Categoria c;
        if (codigo == null) {
            c = new Categoria();
            c.setFechaCreacion(new Date());
            c.setCreadaPor(usuario);
        } else {
            c = categoriaRepo.findById(codigo)
                    .orElseThrow(() -> new IllegalArgumentException("La categoría ya no existe."));
        }
        c.setNombre(limpio);
        c.setHabilitada(habilitada);
        return categoriaRepo.save(c);
    }

    @Override
    @Transactional
    public void eliminar(Integer codigo) {
        Categoria c = categoriaRepo.findById(codigo)
                .orElseThrow(() -> new IllegalArgumentException("La categoría ya no existe."));
        long articulos = articuloRepo.countByCategoria(codigo);
        if (articulos > 0) {
            throw new IllegalArgumentException("No se puede eliminar \"" + c.getNombre() + "\": la usan "
                    + articulos + (articulos == 1 ? " artículo" : " artículos")
                    + ". Cámbieles la categoría o deshabilítela.");
        }
        if (c.getSubCategoriaCollection() != null && !c.getSubCategoriaCollection().isEmpty()) {
            throw new IllegalArgumentException("No se puede eliminar \"" + c.getNombre()
                    + "\": tiene subcategorías. Deshabilítela.");
        }
        categoriaRepo.delete(c);
    }

    /** Nombre sin espacios de más; vacío o de más de 45 caracteres no se acepta. */
    static String limpiarNombre(String nombre) {
        String limpio = nombre == null ? "" : nombre.trim().replaceAll("\\s+", " ");
        if (limpio.isEmpty()) {
            throw new IllegalArgumentException("El nombre de la categoría está vacío.");
        }
        if (limpio.length() > 45) {
            throw new IllegalArgumentException("El nombre de la categoría admite hasta 45 caracteres.");
        }
        return limpio;
    }

    @Override
    @Transactional(readOnly = true)
    public List<Categoria> listarHabilitadas() {
        return categoriaRepo.findAll().stream()
                .filter(Categoria::getHabilitada)
                .sorted(Comparator.comparing(Categoria::getCodigo))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public List<Categoria> listarTodas() {
        return categoriaRepo.findAll().stream()
                .sorted(Comparator.comparing((Categoria c) -> c.getNombre() == null ? "" : c.getNombre(),
                        String.CASE_INSENSITIVE_ORDER))
                .toList();
    }

    @Override
    @Transactional
    public Categoria obtenerOCrear(String nombre, String usuario) {
        String limpio = limpiarNombre(nombre);

        return categoriaRepo.findAll().stream()
                .filter(c -> c.getNombre() != null && c.getNombre().equalsIgnoreCase(limpio))
                .findFirst()
                .orElseGet(() -> {
                    Categoria nueva = new Categoria();
                    nueva.setNombre(limpio);
                    nueva.setFechaCreacion(new Date());
                    nueva.setCreadaPor(usuario);
                    nueva.setHabilitada(true);
                    return categoriaRepo.save(nueva);
                });
    }
}
