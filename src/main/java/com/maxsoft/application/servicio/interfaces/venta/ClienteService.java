/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.venta;

import com.maxsoft.application.modelo.Cliente;
import java.util.List;

/**
 *
 * @author maximilianoalmonte
 */
public interface ClienteService {

    Cliente guardar(Cliente obj);

    /**
     * Guarda el cliente y, si cambió su límite de crédito, deja el cambio en
     * el histórico con el usuario y el motivo.
     */
    Cliente guardar(Cliente obj, String usuario, String motivoCambioLimite);

    List<Cliente> getLista();

    /**
     * Crea un cliente desde el fiado del POS con lo mínimo: nombre (obligatorio
     * y que no exista otro igual), apodo, celular y dirección. El límite solo
     * lo puede poner quien tiene permiso de editar clientes; si no, queda sin
     * límite y se le pone después en Clientes.
     */
    Cliente crearRapido(String nombre, String apodo, String celular, String direccion,
            java.math.BigDecimal limiteCredito, String usuario);

    /**
     * Cliente de las ventas de contado y del delivery sin cliente: PUBLICO
     * GENERAL, buscado por nombre (antes se tomaba el primero de la lista).
     *
     * @throws IllegalStateException si no existe
     */
    Cliente getClienteGenerico();
}
