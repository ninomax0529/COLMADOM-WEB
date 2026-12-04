# CLAUDE.md

This file provides guidance to Claude Code (claude.ai/code) when working with code in this repository.

**Idioma:** responder siempre en español (mensajes, documentación y commits).

## 🇩🇴 Contexto del Negocio: Colmado (República Dominicana)
Este sistema gestiona las operaciones diarias de un comercio minorista local (Colmado) en Republeica Dominicana 
  . Conceptos clave a mantener:
- **POS / Ventas:** Debe ser extremadamente rápido. Soporta búsqueda por código de barra, teclado o selección rápida.
- **CxC (Cuentas por Cobrar / "El Fiado"):** Gestión de clientes locales con límites de crédito. Las ventas pueden ser a crédito y se registran en el balance del cliente.
- **CxP (Cuentas por Pagar):** Deudas con proveedores/distribuidores (ej: Cervecería, Brugal, Merca, etc.).
- **Inventario y Merma:** Registro estricto de productos que se dañan, rompen o vencen (mermas), restando stock sin generar venta.
- **Compras:** Abastecimiento de mercancía que actualiza costos y existencias.
- **delivery:** Gestion de las ventas por delivey y liquidaciion de delivery.


## Resumen

COLMADOM-WEB es un sistema web de punto de venta / ERP para un colmado, construido con **Vaadin Flow 24.6 (UI Java del lado del servidor) + Spring Boot 3.4 + Spring Data JPA sobre MySQL**, Java 21. El código, los identificadores y los textos de la UI están en español. La zona horaria de la app se fija a `America/Santo_Domingo` en `Application.main`.

## Comandos

```bash
./mvnw                                  # goal por defecto: spring-boot:run (modo dev, http://localhost:8082, abre el navegador)
./mvnw clean package -Pproduction       # JAR de producción (frontend incluido) -> target/COLMADOM-WEB-1.0-SNAPSHOT.jar
./mvnw spotless:apply                   # formatea Java con eclipse-formatter.xml
./mvnw dependency:tree > deps.txt       # buscar librerías duplicadas o en conflicto
./mvnw verify -Pit                      # pruebas de integración (levanta la app y corre clases *IT con failsafe)
./mvnw test -Dtest=NombreClase#metodo   # una sola prueba
```

En Windows usar `mvnw.cmd`. Pruebas en `src/test/java/.../venta/` (`CalculoFacturaUtilTest`, `ItbisIncluidoTest`, `LineaPosUtilTest`, `MontosRapidosTest`, `NombreArticuloTest`) y `.../inventario/` (`ClasificacionAbcUtilTest`, `ConteoCiclicoUtilTest`, `TrasladoMostradorUtilTest`): son unitarias y no usan BD, así que el build de NetBeans (`mvn install`) las corre sin la app ni MySQL. Las pruebas `@SpringBootTest` contra la BD real se eliminaron porque escribían en `db_colmadom` y rompían el build; no volver a agregar pruebas que escriban en la BD real.

## Base de datos

- Configuración por perfiles: `application.properties` (común), `application-dev.properties` (credenciales locales, devmode, navegador, logs DEBUG) y `application-prod.properties` (credenciales por `DB_URL`/`DB_USER`/`DB_PASSWORD`, logs INFO en `logs/colmadom.log`). El perfil lo graba Maven vía `@spring.profiles.active@`: `dev` por defecto, `prod` con `-Pproduction`; se puede forzar con `SPRING_PROFILES_ACTIVE`.
- MySQL 8 en `localhost:3307/db_colmadom` (credenciales de desarrollo en `application-dev.properties`). Todo acceso JDBC directo (p. ej. JasperReports en `ReporteServiceImpl`) usa el `DataSource` de Spring inyectado; no crear conexiones con `DriverManager` ni credenciales en código.
- Hibernate **no** gestiona el esquema (`ddl-auto` no está en create/update). El volcado completo (estructura, datos y funciones) está en `sql/COLMADO_DB_AAAAMMDD.sql`; se rehace con `mysqldump --single-transaction --no-tablespaces --routines --triggers --events --set-gtid-purged=OFF --databases db_colmadom`.
- Cambios de esquema con **Flyway**: crear `src/main/resources/db/migration/V<AAAAMMDD>__descripcion.sql` (si hay dos el mismo día, `V<AAAAMMDD>_2__…`); se aplica solo al arrancar. La BD existente quedó como baseline `20261112`; los scripts de `sql/` son históricos (ya aplicados) y no se deben editar.
- Dinero, cantidades y tasas siempre en `BigDecimal` (columnas `DECIMAL`), nunca `double`. Los cálculos de línea van en `CalculoFacturaUtil`.
- Los repositorios usan mucho `nativeQuery = true` con SQL en strings, así que al renombrar columnas/tablas hay que actualizar también esas consultas.

## Arquitectura

Todo el código está en `src/main/java/com/maxsoft/application`:

- `modelo/` — entidades JPA (un solo paquete). `dto/` — proyecciones/DTOs para grids y reportes. `enums/`.
- `repo/` — repositorios Spring Data.
- `servicio/interfaces/<area>/` + `servicio/impl/<area>/` — cada servicio es una interfaz con su `*Impl`, agrupados por área: `compra`, `cxc` (cuentas por cobrar / facturas de venta, recibos de ingreso), `cxp` (cuentas por pagar), `delivery`, `inventario`, `venta`, `reporte`. Las vistas inyectan la interfaz.
- Inventario: no hay eventos de Spring. Las ventas, anulaciones y devoluciones llaman directamente a `SalidaInventarioService` / `EntradaDeInventarioService`, que registran el kardex con `MovimientoInventarioService` (bloquea la existencia con `FOR UPDATE`). `InventarioService` solo valida stock antes de vender.
- `view/` — UI Vaadin (ver abajo). `view/componente/` contiene widgets reutilizables (barras del POS, diálogos de cobro, filtros); `view/dialogo/` diálogos compartidos.
- `reporte/` + `src/main/resources/reporte/` — JasperReports (archivos `.jasper`); la impresión también pasa por `servicio/impl/venta/ImpresionDirectaService`.
- `util/` — `CalculoFacturaUtil` (totales/impuestos de factura), `LineaPosUtil` (líneas del POS con multi-empaque: factor, precio por presentación, línea nueva; sin UI y con pruebas), `ClasificacionAbcUtil` (ABC de artículos por valor y rotación, Pareto 80/95, demanda diaria y mínimo/máximo sugeridos; sin BD y con pruebas), `ConteoCiclicoUtil` (qué artículos toca contar hoy según su clase ABC; con pruebas), `TrasladoMostradorUtil` (cuándo hay que trasladar del almacén principal al mostrador: mostrador en su mínimo y existencia en otro almacén; con pruebas), `FiltroUtil`/`FiltroGenerico` (filtrado de grids), `SonidoUtil` (reproduce archivos de `META-INF/resources/sounds`), `NavigationContext` (ver abajo).

### Estructura de UI / navegación

- `MainLayout` (`@Route("/")`, `@Layout("modulo")`) es el contenedor principal; su menú lateral se arma con las rutas anotadas con `@Menu` vía `MenuConfiguration`.
- Cada módulo de negocio tiene su propio `AppLayout` anotado `@Route("mdlXxx") @Layout("<prefijo>") @Menu(order=N)` — p. ej. `view/delivery/ModuloDelivery` (`@Layout("delivery")`), `ModuloCompra`, `ModuloCuentaPorCobrar`, `ModuloCuentaPorPagar`. El módulo arma su drawer con `RouterLink`s explícitos a sus vistas y un enlace "Salir" a `ModuloPrincipal`.
- Las vistas de un módulo usan rutas con el prefijo del layout (p. ej. `@Route("delivery/liquidacionDelivery")`); así Vaadin las coloca dentro del AppLayout de ese módulo. Para agregar una vista a un módulo: darle el prefijo de ruta del módulo y añadir el enlace en `createDrawer()` del módulo.
- Patrón común: vista de lista/consulta (`XxxView` / `ConsultaXxxView`) + vista de formulario (`RegistroXxxView`). Los objetos se pasan entre vistas con `NavigationContext.store(obj)` → clave → `NavigationContext.retrieve(clave, Tipo)` (uso único, mapa estático en memoria).
- Server push habilitado (`@Push(AUTOMATIC, WEBSOCKET_XHR)` en `Application`) para vistas en tiempo real como el monitor de delivery. Tema: `src/main/frontend/themes/gestion-colmadom`.
- Vistas vigentes con sufijo de versión: el POS es `venta/puntoVenta/PuntoDeVentaView17` (ruta `puntoDeVentav17`, en el menú) y el formulario de artículo es `inventario/articulo/RegistrarArticuloViewV4` (lo abre `ArticuloView`). Las versiones anteriores se borraron (están en el historial de git).
- El POS (`PuntoDeVentaView17`) delega en `view/componente/pos/`: `GridTicketPos` (grid de líneas), `ImpresoraFacturaPos` (impresión kiosk del PDF), `DialogoAnulacionFactura`, `ScriptsNavegadorPos` (JS de atajos Alt y foco del buscador; los `@ClientCallable` que llama siguen en la vista) y los demás diálogos/paneles. La lógica de líneas va en `LineaPosUtil`, no en la vista.

## Seguridad y permisos

- Inicio de sesión con Spring Security (`seguridad/`). Roles fijos en `enums/RolUsuario`, guardados en `usuario.rol`: la escalera ADMINISTRADOR ⊃ SUPERVISOR ⊃ CAJERO y, fuera de ella, AUDITOR (`soloLectura()`: nunca tiene permisos de tipo ACCION, lo impone `MatrizPermisos`; por defecto ve todas las pantallas y la bitácora, sin POS).
- Toda escritura debe ir con un permiso de tipo ACCION y toda consulta debe poder abrirse con uno de tipo VER (p. ej. `@RequierePermiso({Permiso.INV_MERMAS, Permiso.INV_CONSULTAR_MOVIMIENTOS})`), si no el Auditor queda sin ver o, peor, con un botón que escribe.
- Lo que puede hacer cada rol lo decide el administrador en **Usuarios → Permisos** (`view/seguridad/PermisosPanel`). El catálogo es `enums/Permiso` (módulo `ModuloSistema`, tipo VER/ACCION y roles predeterminados). La tabla `permiso_rol` solo guarda lo que difiere del predeterminado. El Administrador tiene siempre todo y el módulo SEGURIDAD es solo suyo. Los nombres del enum se guardan en la base: no renombrarlos. Un permiso nuevo va al final de su módulo.
- **Pantalla nueva:** anotarla con `@RequierePermiso(Permiso.X)` (o `@RequierePermiso(modulos = ModuloSistema.X)` en el layout de un módulo) junto con `@PermitAll`. `ControlDePermisos` la revisa al navegar y los menús la esconden con `AccesoVista.puedeAbrir`. No usar `@RolesAllowed(R_SUPERVISOR)`.
- **Botón de una acción:** `boton.setVisible(AccesoVista.tienePermiso(Permiso.X))`.
- **Servicio:** primera línea del método `permisos.exigir(Permiso.X)` (campo `@Autowired Permisos permisos`). Es la protección real; esconder el botón es solo comodidad. No ponerlo en métodos que también llaman la venta o el kardex por dentro.
- **Operaciones del POS que se autorizan con clave** (anular, devolución, cerrar caja, movimiento de caja): `OperacionSupervisor` trae su permiso; la vista usa `conSupervisor(...)` y el servicio `permisos.exigir(operacion)`.
- Los eventos de acceso, autorizaciones y cambios de permisos quedan en `bitacora_acceso` (`BitacoraAccesoService`). Despliegue seguro: `docs/despliegue-seguro.md`.

## Convenciones

- Logs con SLF4J: `private static final org.slf4j.Logger log = org.slf4j.LoggerFactory.getLogger(X.class);`. No usar `System.out` ni `printStackTrace`.

## Precauciones

- El repositorio de facturas de venta es `repo/FacturaDeventaRepo.java` (interfaz `FacturaDeventaRepo`). Antes el índice de git tenía una copia con otra capitalización (`FacturaDeVentaRepo.java`) que chocaba en Windows; ya se quitó, no volver a crearla.
