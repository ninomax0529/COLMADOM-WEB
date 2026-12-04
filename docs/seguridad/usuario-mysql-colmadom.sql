-- =====================================================================
-- Usuario de MySQL propio para COLMADOM-WEB (en lugar de root).
--
-- Se corre UNA vez, como root, en el servidor de producción:
--   mysql -uroot -p -P3307 -h127.0.0.1 < usuario-mysql-colmadom.sql
--
-- ANTES de correrlo, cambie 'CAMBIE_ESTA_CLAVE' por una clave larga
-- (mínimo 16 caracteres) y guárdela: va en la variable DB_PASSWORD.
--
-- Qué puede hacer este usuario: todo DENTRO de db_colmadom (la app y
-- Flyway crean y alteran tablas allí), y casi nada fuera de ella: no lee
-- datos de otras bases, no crea usuarios de MySQL ni cambia la configuración
-- del servidor (solo puede ver el código de las funciones, para el respaldo).
-- Solo puede conectarse desde esta misma PC (la app corre aquí); las cajas
-- entran por el navegador, nunca directo a MySQL.
-- =====================================================================

CREATE USER IF NOT EXISTS 'colmadom_app'@'localhost' IDENTIFIED BY 'CAMBIE_ESTA_CLAVE';
CREATE USER IF NOT EXISTS 'colmadom_app'@'127.0.0.1' IDENTIFIED BY 'CAMBIE_ESTA_CLAVE';
CREATE USER IF NOT EXISTS 'colmadom_app'@'::1' IDENTIFIED BY 'CAMBIE_ESTA_CLAVE';

GRANT ALL PRIVILEGES ON db_colmadom.* TO 'colmadom_app'@'localhost';
GRANT ALL PRIVILEGES ON db_colmadom.* TO 'colmadom_app'@'127.0.0.1';
GRANT ALL PRIVILEGES ON db_colmadom.* TO 'colmadom_app'@'::1';

-- Para el respaldo (mysqldump --routines): ver el código de las funciones
-- de la base (BALANCE_PENDIENTE_FACT_VENTA, etc.), que son de root. Es solo
-- lectura; sin esto el respaldo sale SIN las funciones y sin avisar.
GRANT SHOW_ROUTINE ON *.* TO 'colmadom_app'@'localhost';
GRANT SHOW_ROUTINE ON *.* TO 'colmadom_app'@'127.0.0.1';
GRANT SHOW_ROUTINE ON *.* TO 'colmadom_app'@'::1';

-- Comprobar:
SHOW GRANTS FOR 'colmadom_app'@'127.0.0.1';
