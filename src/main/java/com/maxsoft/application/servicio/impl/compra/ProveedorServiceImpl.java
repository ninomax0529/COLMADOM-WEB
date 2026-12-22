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
       return repo.save(proveedor);
    }

    @Autowired
    com.maxsoft.application.repo.PlazoRepo plazoRepo;

    @Override
    public List<com.maxsoft.application.modelo.Plazo> plazos() {
        return plazoRepo.findAllByOrderByDiasAscCodigoAsc();
    }

}
