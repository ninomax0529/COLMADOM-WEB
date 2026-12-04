# Despliegue seguro de COLMADOM-WEB

Guía para poner el sistema en la PC servidor del colmado y usarlo desde una o varias cajas.

## 1. Cómo se arma

| Pieza | Dónde |
|---|---|
| App (JAR) | PC servidor: `./mvnw clean package -Pproduction` → `target/COLMADOM-WEB-1.0-SNAPSHOT.jar` |
| MySQL 8 | PC servidor, puerto 3307 |
| Cajas | Cualquier PC, tablet o celular de la red, **solo con el navegador** |

Las cajas nunca se conectan a MySQL: solo el servidor habla con la base de datos.

## 2. Usuario de MySQL propio (no usar `root`)

1. Abra `docs/seguridad/usuario-mysql-colmadom.sql` y cambie `CAMBIE_ESTA_CLAVE` por una clave larga (16 o más caracteres).
2. Córralo una vez como root:
   ```
   mysql -uroot -p -P3307 -h127.0.0.1 < docs/seguridad/usuario-mysql-colmadom.sql
   ```
3. Use ese usuario en las variables del punto 3.

## 3. Variables de entorno

| Variable | Obligatoria | Ejemplo / valor por defecto |
|---|---|---|
| `DB_PASSWORD` | Sí | la clave de `colmadom_app` |
| `DB_USER` | No | `colmadom_app` (por defecto `root`: cámbielo) |
| `DB_URL` | No | `jdbc:mysql://localhost:3307/db_colmadom` |
| `PORT` | No | `8082` |
| `SERVER_ADDRESS` | No | `0.0.0.0` (todas las cajas de la red). `127.0.0.1` = solo esta PC |
| `SPRING_PROFILES_ACTIVE` | No | `prod` (viene en el JAR). Con HTTPS: `prod,https` |

Ejemplo de arranque en Windows (archivo `iniciar-colmadom.bat`, guardado donde solo el administrador de Windows lo pueda leer):

```bat
set DB_USER=colmadom_app
set DB_PASSWORD=la-clave-larga
java -jar COLMADOM-WEB-1.0-SNAPSHOT.jar
```

## 4. Una sola caja (la misma PC)

Ponga `SERVER_ADDRESS=127.0.0.1`. Nadie de la red podrá entrar y no hace falta HTTPS. Las cajas entran a `http://localhost:8082`.

## 5. Varias cajas en la red

### 5.1 Firewall de Windows (en el servidor)

Abra el puerto **solo para la red privada** (no para redes públicas):

```powershell
New-NetFirewallRule -DisplayName "COLMADOM-WEB" -Direction Inbound -Protocol TCP -LocalPort 8082 -Action Allow -Profile Private
```

Y verifique que el Wi-Fi/red del colmado esté marcado como **Privada** en Windows.

Conviene darle al servidor una **IP fija** en el router (p. ej. `192.168.1.10`).

### 5.2 HTTPS (recomendado con varias cajas)

Sin HTTPS, las claves y la sesión viajan legibles por el Wi-Fi. Con HTTPS van cifradas.

**a) Crear el certificado** en el servidor (keytool viene con Java). Cambie la IP y el nombre por los del servidor:

```powershell
keytool -genkeypair -alias colmadom -keyalg RSA -keysize 2048 -storetype PKCS12 `
  -keystore C:\colmadom\colmadom.p12 -validity 3650 `
  -dname "CN=colmado-servidor, O=Colmado, C=DO" `
  -ext "SAN=dns:colmado-servidor,dns:localhost,ip:192.168.1.10,ip:127.0.0.1"
```

Le pedirá una clave para el certificado: guárdela (va en `SSL_KEYSTORE_PASSWORD`).

**b) Arrancar con HTTPS:**

```bat
set SPRING_PROFILES_ACTIVE=prod,https
set SSL_KEYSTORE=file:C:/colmadom/colmadom.p12
set SSL_KEYSTORE_PASSWORD=la-clave-del-certificado
set DB_USER=colmadom_app
set DB_PASSWORD=la-clave-larga
java -jar COLMADOM-WEB-1.0-SNAPSHOT.jar
```

Las cajas entran a `https://192.168.1.10:8082`. Con este perfil la cookie de sesión solo viaja cifrada.

**c) Que cada caja confíe en el certificado** (si no, el navegador avisa "No es seguro" y la impresión directa del POS puede fallar):

1. Exporte el certificado público en el servidor:
   ```powershell
   keytool -exportcert -alias colmadom -keystore C:\colmadom\colmadom.p12 -rfc -file C:\colmadom\colmadom.crt
   ```
2. Copie `colmadom.crt` a cada caja, doble clic → **Instalar certificado** → *Equipo local* → *Colocar en el siguiente almacén* → **Entidades de certificación raíz de confianza**.
3. Cierre y abra el navegador.

El certificado dura 10 años. Si cambia la IP del servidor, hay que crear otro.

## 6. Usuarios y claves

- Cada persona con **su propio usuario** (pantalla *Usuarios*, solo administrador). No compartir el usuario del administrador.
- Rol **Cajero** para quien solo vende; **Supervisor** para quien anula, cierra caja o maneja inventario; **Administrador** solo para el dueño.
- La sesión se cierra sola tras 15 minutos sin uso (salvo en el POS): `colmadom.seguridad.inactividad-minutos`.
- 5 claves malas bloquean al usuario 15 minutos. Revise la *Bitácora de acceso* si hay muchos fallos.

## 7. Respaldo de la base de datos

Un respaldo diario en otro disco o memoria USB. Ejemplo (Programador de tareas de Windows, todos los días a la 1:00 a.m.):

```bat
"C:\Program Files\MySQL\MySQL Server 8.4\bin\mysqldump.exe" -ucolmadom_app -p%DB_PASSWORD% -P3307 -h127.0.0.1 ^
  --single-transaction --no-tablespaces --routines db_colmadom > D:\respaldos\colmadom-%date:~-4%%date:~3,2%%date:~0,2%.sql
```

- `--no-tablespaces`: sin esto `colmadom_app` da *"you need the PROCESS privilege"* (MySQL 8).
- `--routines`: incluye las 4 funciones de la base; necesita el permiso `SHOW_ROUTINE` que da el script del punto 2.

Pruebe de vez en cuando que el respaldo se puede restaurar en una base de prueba.
