package com.maxsoft.application.repo;

import com.maxsoft.application.modelo.FormaPagoReciboIngreso;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface FormaPagoReciboIngresoRepo extends JpaRepository<FormaPagoReciboIngreso, Integer> {

    /** Formas de pago de un recibo, en el orden en que se registraron. */
    @Query("SELECT f FROM FormaPagoReciboIngreso f WHERE f.recibo.codigo = :recibo ORDER BY f.codigo")
    List<FormaPagoReciboIngreso> findByRecibo(@Param("recibo") Integer recibo);

    /** [recibo, forma, monto, referencia] de varios recibos, para la consulta de recibos. */
    @Query("SELECT f.recibo.codigo, f.forma, f.monto, f.referencia FROM FormaPagoReciboIngreso f"
            + " WHERE f.recibo.codigo IN :recibos ORDER BY f.recibo.codigo, f.codigo")
    List<Object[]> findByRecibos(@Param("recibos") java.util.Collection<Integer> recibos);
}
