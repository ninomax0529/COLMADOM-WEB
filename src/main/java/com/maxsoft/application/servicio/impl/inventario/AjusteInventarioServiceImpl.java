 package com.maxsoft.application.servicio.impl.inventario;

import com.maxsoft.application.modelo.AjusteInventario;
import com.maxsoft.application.modelo.DetalleAjusteInventario;
import com.maxsoft.application.repo.AjusteInventarioRepo;
import com.maxsoft.application.servicio.interfaces.inventario.AjusteInventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.EntradaDeInventarioService;
import com.maxsoft.application.servicio.interfaces.inventario.SalidaInventarioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.List;

@Service
public class AjusteInventarioServiceImpl implements AjusteInventarioService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    private final AjusteInventarioRepo ajusteRepo;
    private final EntradaDeInventarioService entradaInventarioService;
    private final SalidaInventarioService salidaInventarioService;

    @Autowired
    public AjusteInventarioServiceImpl(AjusteInventarioRepo ajusteRepo,
            EntradaDeInventarioService entradaInventarioService,
            SalidaInventarioService salidaInventarioService) {
        this.ajusteRepo = ajusteRepo;
        this.entradaInventarioService = entradaInventarioService;
        this.salidaInventarioService = salidaInventarioService;
    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public AjusteInventario procesarAjusteTransaccional(AjusteInventario ajuste,
            List<DetalleAjusteInventario> detalles,
            String usuario) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_AJUSTES);

        // 1. Validaciones de entrada
        if (detalles == null || detalles.isEmpty()) {
            throw new IllegalArgumentException("No se pueden procesar ajustes sin detalles.");
        }
        if (ajuste.getTipoAjuste() == null) {
            throw new IllegalArgumentException("El tipo de ajuste es requerido.");
        }

        // 2. Asociar cabecera y detalles
        ajuste.setFechaRegistro(new Date());
        
        detalles.forEach(d -> {
            d.setAjusteInventario(ajuste);
            d.setCantidadFisicaBase(d.getFactorConversion().multiply(d.getCantidad()));
            d.setCodigo(null);
        });
        ajuste.setDetalleAjusteInventarioCollection(detalles);

        // 3. Persistir el ajuste principal para obtener su ID generado
        AjusteInventario ajusteGuardado = ajusteRepo.saveAndFlush(ajuste);

        // 4. Delegar la generación del documento de inventario a su respectivo servicio
        // Codigo 1 = Incremento (Entrada) | Codigo 2 = Decremento (Salida)
        if (ajusteGuardado.getTipoAjuste().getCodigo() == 1) {
            this.entradaInventarioService.crearEntradaPorAjuste(ajusteGuardado, detalles);
        } else {
            this.salidaInventarioService.crearSalidaPorAjuste(ajusteGuardado, detalles);
        }

        return ajusteGuardado;
    }

    @Override
    public AjusteInventario guardar(AjusteInventario obj) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.INV_AJUSTES);
        return ajusteRepo.save(obj);
    }

    @Override
    public List<AjusteInventario> getLista() {
        return ajusteRepo.findAll();
    }

    @Override
    public List<DetalleAjusteInventario> getDetalle(int codigoAjuste) {
        
        return  ajusteRepo.getDetalle(codigoAjuste);
              
    }
}