# UCanScan — Backend (Spring Boot)

Backend del sistema académico de inventario multitienda **UCanScan**, desarrollado para **Desarrollo de Aplicaciones Móviles (DSY1105), Duoc UC**.

**Repositorio backend:** https://github.com/SuperBarman/UCanScan-Backend
**Aplicación Android:** https://github.com/SuperBarman/UCanScan

## Arquitectura

Dos microservicios **independientes**, implementados en **Java 21, Spring Boot, Maven y Spring Data JPA**:

| Microservicio | Puerto local | API pública HTTPS | Persistencia |
|---|---:|---|---|
| `inventario-service` | `8082` | `https://ucanscan-backend.onrender.com/` | PostgreSQL/Neon, BD `ucanscan_inventario` |
| `usuarios-service` | `8083` | `https://ucanscan-usuarios.onrender.com/` | PostgreSQL/Neon, BD `ucanscan_usuarios` |

```text
Android (Kotlin + Compose)
    ├── Retrofit → inventario-service (Render) → PostgreSQL (Neon)
    └── Retrofit → usuarios-service   (Render) → PostgreSQL (Neon)

Android también conserva Room/SQLite para persistencia local,
sin sincronización automática con la base remota.
```

Los servicios de Render pueden tardar en responder tras un periodo de inactividad. Los datos de prueba no son datos personales reales.

## Estructura

```text
UCanScan-Backend/
├── inventario-service/
│   ├── src/
│   ├── scripts/
│   └── pom.xml
├── usuarios-service/
│   ├── src/
│   ├── scripts/
│   ├── docs/
│   └── pom.xml
├── docs/
│   ├── endpoints-inventario.md
│   ├── arquitectura.md
│   └── ...
├── docker-compose.yml
├── docker-compose.usuarios.yml
└── README.md
```

## Funcionalidades de inventario

- Catálogo de productos y stock por sucursal.
- Consulta de existencias y mínimos.
- Registro de **ENTRADA**, **SALIDA** y **CONTEO** mediante transacciones que actualizan stock e historial.
- Validación de cantidades y rechazo de salidas con stock insuficiente.
- Consulta del historial de movimientos.

### Endpoints de inventario

| Método | Ruta | Propósito |
|---|---|---|
| GET | `/api/salud` | Salud del servicio |
| GET | `/api/productos` | Lista de productos |
| POST | `/api/productos` | Crear producto |
| GET | `/api/stock` | Existencias de todas las sucursales |
| GET | `/api/stock/{productoId}/{sucursalId}` | Consultar stock específico |
| PUT | `/api/stock/{productoId}/{sucursalId}` | Definir/corregir stock |
| GET | `/api/movimientos` | Historial de movimientos |
| POST | `/api/movimientos` | Registrar movimiento y actualizar stock |

Ejemplo de **entrada de stock**:

```http
POST /api/movimientos
Content-Type: application/json

{"tipo":"ENTRADA","productoId":"P1","sucursalId":"S1","cantidad":2}
```

El servidor determina el nuevo stock; Android no debe simular el cambio usando solo Room. La operación `PUT /api/stock/...` **sobrescribe** la cantidad y no sustituye una entrada o salida. Consulta el contrato detallado en [`docs/endpoints-inventario.md`](docs/endpoints-inventario.md).

## Funcionalidades de usuarios

- Inicio de sesión con contraseña protegida mediante **BCrypt**.
- Token Bearer de sesión con vigencia de 12 horas; el servidor almacena el hash SHA-256 del token.
- Perfil privado, actualización de nombre, cambio de contraseña y cierre de sesión.
- Roles: `ADMINISTRADOR`, `GERENTE`, `ENCARGADO_BODEGA`, `OPERADOR`.
- Solo **ADMINISTRADOR** puede crear cuentas, listar usuarios y modificar roles. El registro libre está cerrado; la ruta antigua `/registro` permanece protegida.
- Recuperación mediante **código de respaldo de un solo uso**, válido durante 30 días. No se envían correos electrónicos ni se utiliza SMTP.

### Endpoints de usuarios

Todas las rutas usan el prefijo `/api/usuarios`.

| Método | Ruta | Autorización |
|---|---|---|
| GET | `/salud` | Pública |
| POST | `/login` | Pública |
| POST | `/registro` | ADMINISTRADOR (compatibilidad) |
| POST | `/admin/crear` | ADMINISTRADOR |
| GET | `/admin/lista` | ADMINISTRADOR |
| PUT | `/admin/{id}/rol` | ADMINISTRADOR |
| GET | `/perfil` | Bearer válido |
| PUT | `/perfil` | Bearer válido |
| POST | `/cambiar-clave` | Bearer válido |
| POST | `/logout` | Bearer válido |
| POST | `/recuperacion/generar` | Bearer válido |
| POST | `/recuperacion/restablecer` | Pública, exige código previo válido |

Ejemplo de login:

```http
POST /api/usuarios/login
Content-Type: application/json

{"correo":"usuario@ejemplo.cl","contrasena":"CONTRASENA_DE_PRUEBA"}
```

En rutas privadas el cliente envía `Authorization: Bearer TOKEN`. No subir ni compartir contraseñas o tokens. Los códigos de respaldo se devuelven una sola vez; el servidor guarda solamente su hash y anula el código tras utilizarlo.

## Ejecución local en Windows

Requisitos: **JDK 21, Maven, Docker Desktop/Compose** y puertos libres 8082, 8083, 5432 y 5433.

Desde la raíz del repositorio, iniciar las dos bases de datos PostgreSQL locales (consultar los archivos Compose si los contenedores ya existían):

```powershell
cd D:\UcanScan_backend
docker compose up -d
docker compose -f docker-compose.usuarios.yml up -d
```

En **terminales separadas**:

```powershell
cd D:\UcanScan_backend\inventario-service
mvn spring-boot:run
```

```powershell
cd D:\UcanScan_backend\usuarios-service
mvn spring-boot:run
```

Comprobar salud y datos desde PowerShell:

```powershell
Invoke-RestMethod http://localhost:8082/api/salud
Invoke-RestMethod http://localhost:8082/api/productos
Invoke-RestMethod http://localhost:8082/api/stock
Invoke-RestMethod http://localhost:8083/api/usuarios/salud
```

En Render, las cadenas de conexión se establecen mediante variables de entorno **privadas** como `DB_URL`, `DB_USER` y `DB_PASSWORD`. La configuración permite `PORT` para cada servicio. Para crear un primer administrador se contemplan `ADMIN_EMAIL` y `ADMIN_PASSWORD` durante la inicialización; no deben permanecer publicadas ni guardarse en Git.

## Pruebas

Ejecutar por separado las pruebas Maven:

```powershell
cd D:\UcanScan_backend\inventario-service
mvn test

cd D:\UcanScan_backend\usuarios-service
mvn test
```

Scripts de integración desde la raíz del repositorio:

```powershell
cd D:\UcanScan_backend
.\usuarios-service\scripts\probar-roles.ps1 -BaseUrl "https://ucanscan-usuarios.onrender.com"
```

El script de roles se utilizó para comprobar acceso no autorizado (`401`) y rechazo de operaciones administrativas por un operador (`403`). La etapa de usuarios registró **19 pruebas unitarias Java aprobadas**. Usar cuentas ficticias y **no ejecutar scripts que creen movimientos de prueba sobre Neon sin intención explícita**.

Otros scripts de inventario se documentan en [`inventario-service/scripts/README.md`](inventario-service/scripts/README.md).

## Despliegue y seguridad

- Ambos servicios están desplegados en **Render** con bases PostgreSQL separadas en **Neon**.
- Las credenciales y URLs JDBC privadas deben configurarse en Render, nunca escribirse en el repositorio.
- **Limitación pendiente:** aunque `usuarios-service` verifica los permisos administrativos, `inventario-service` todavía **no valida por sí mismo** el Bearer ni los roles para sus endpoints. Ocultar pantallas en Android **no protege** estas rutas. Este backend es un **prototipo académico con datos ficticios**, no apto para producción sin esa protección.
- El código de recuperación es válido solo si el usuario lo generó previamente mientras tenía sesión; no reemplaza una recuperación por correo.
- No subir archivos `.env`, valores secretos, credenciales, tokens, keystores, directorios `target/` ni bases de datos locales a GitHub.

## Equipo

Proyecto académico desarrollado por:

- Mario Contreras
- Angelo Mora
- Lukas Riquelme

El código se trabajó en ramas de funcionalidad; la integración a `main` se realiza tras revisar cambios y pruebas. El repositorio Android documenta también la compilación del APK firmado y las pruebas en un teléfono real.
