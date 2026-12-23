/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.maxsoft.application.servicio.interfaces.compra;

import com.maxsoft.application.modelo.Proveedor;

import java.util.List;
import java.util.Optional;

public interface ProveedorService {

    List<Proveedor> getLista();

    List<Proveedor> buscarPorNombre(String nombre);

    Optional<Proveedor> buscarPorCodigo(Integer codigo);

    Optional<Proveedor> buscarPorRnc(String rnc);

    Proveedor guardar(Proveedor proveedor);

    /** Plazos de pago que se le pueden asignar a un proveedor, del más corto al más largo. */
    List<com.maxsoft.application.modelo.Plazo> plazos();

    /** Tipos de suplidor (Formal, Informal…). */
    List<com.maxsoft.application.modelo.TipoSuplidor> tiposSuplidor();

    /** El RNC o la cédula sin guiones ni espacios; null si está vacío. */
    static String normalizarRnc(String rnc) {
        if (rnc == null) {
            return null;
        }
        String s = rnc.replace("-", "").replace(" ", "").trim();
        return s.isEmpty() ? null : s;
    }

    /**
     * Qué está mal en los datos del suplidor (null si nada): nombre
     * obligatorio; RNC (9 dígitos) o cédula (11) si se indica; email con @;
     * días de entrega 0–180 y límite de crédito no negativo.
     */
    static String problema(Proveedor p) {
        if (p.getNombre() == null || p.getNombre().isBlank()) {
            return "Escriba el nombre del suplidor.";
        }
        String rnc = normalizarRnc(p.getRnc());
        if (rnc != null && (!rnc.chars().allMatch(Character::isDigit) || (rnc.length() != 9 && rnc.length() != 11))) {
            return "El RNC debe tener 9 dígitos o la cédula 11 (sin letras). Si no tiene, déjelo vacío.";
        }
        if (p.getEmail() != null && !p.getEmail().isBlank() && !p.getEmail().trim().matches("[^@\\s]+@[^@\\s]+\\.[^@\\s]+")) {
            return "El email no es válido.";
        }
        if (p.getDiasEntrega() != null && (p.getDiasEntrega() < 0 || p.getDiasEntrega() > 180)) {
            return "Los días de entrega deben estar entre 0 y 180.";
        }
        if (p.getLimiteCredito() != null && p.getLimiteCredito().signum() < 0) {
            return "El límite de crédito no puede ser negativo.";
        }
        return null;
    }

}