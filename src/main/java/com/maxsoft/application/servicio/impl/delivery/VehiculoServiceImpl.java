/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.delivery;

import com.maxsoft.application.modelo.Vehiculo;
import com.maxsoft.application.repo.VehiculoRepo;
import com.maxsoft.application.servicio.interfaces.delivery.VehiculoService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class VehiculoServiceImpl implements VehiculoService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    @Autowired
    VehiculoRepo repo;

    @Override
    public Vehiculo guardar(Vehiculo obj) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.DELIVERY_CATALOGOS);
        return repo.save(obj);
    }

    @Override
    public List<Vehiculo> getLista() {
        return repo.getLista();
    }

}
