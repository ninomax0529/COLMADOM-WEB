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

    /** Cuántos artículos suple y cuánto se le debe. */
    record Resumen(long articulos, java.math.BigDecimal debe) {

        public static final Resumen VACIO = new Resumen(0, java.math.BigDecimal.ZERO);
    }

    /** Resumen de cada suplidor por código (los que no aparecen: {@link Resumen#VACIO}). */
    java.util.Map<Integer, Resumen> resumen();

    /** Habilita o deshabilita un suplidor sin pasar por el formulario. */
    void cambiarHabilitado(Integer codigo, boolean habilitado);

    /** Texto que se busca en la lista: nombre, RNC (sin guiones), teléfonos y contacto. */
    static boolean coincide(Proveedor p, String texto) {
        if (texto == null || texto.isBlank()) {
            return true;
        }
        String t = texto.trim().toLowerCase();
        String sinGuiones = t.replace("-", "").replace(" ", "");
        return contiene(p.getNombre(), t) || contiene(p.getContacto(), t)
                || (!sinGuiones.isEmpty() && (contiene(normalizarRnc(p.getRnc()), sinGuiones)
                || contiene(soloDigitos(p.getTelefono()), sinGuiones)
                || contiene(soloDigitos(p.getCelular()), sinGuiones)))
                || (p.getCodigo() != null && String.valueOf(p.getCodigo()).equals(t));
    }

    private static boolean contiene(String campo, String t) {
        return campo != null && campo.toLowerCase().contains(t);
    }

    private static String soloDigitos(String s) {
        return s == null ? null : s.replaceAll("[^0-9]", "");
    }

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