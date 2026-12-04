/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.maxsoft.application.servicio.impl.delivery;

import com.maxsoft.application.modelo.Delivery;
import com.maxsoft.application.repo.DeliveryRepo;
import com.maxsoft.application.servicio.interfaces.delivery.DeliveryService;
import java.util.List;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Service
public class DeliveryServiceImpl implements DeliveryService {

    /** Revisa en el servicio que el rol pueda hacer la operación (no solo en la pantalla). */
    @org.springframework.beans.factory.annotation.Autowired
    private com.maxsoft.application.seguridad.Permisos permisos;

    @Autowired
    DeliveryRepo repo;

    @Override
    public List<Delivery> getLista() {
        return repo.getLista();
    }

    @Override
    public List<Delivery> getHabilitados() {
        return repo.getLista().stream()
                .filter(d -> Boolean.TRUE.equals(d.getHabilitado()))
                .toList();
    }

    @Override
    public Delivery guardar(Delivery obj) {
        permisos.exigir(com.maxsoft.application.enums.Permiso.DELIVERY_CATALOGOS);
        return repo.save(obj);
    }

}
