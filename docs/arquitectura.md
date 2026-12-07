# Arquitectura UCanScan (propuesta de EFT)

```text
ANDROID (Kotlin + Compose)
  Screens -> ViewModel -> Repository -> Retrofit -> HTTP/JSON
                                          |                       |
                       usuarios-service (puerto 8083)   inventario-service (puerto 8082)
                       Controller -> Service -> JPA     Controller -> Service -> JPA
                                          |                       |
                                      PostgreSQL              PostgreSQL

ANDROID sigue teniendo Room / SQLite para almacenamiento local.
```

## Servicios

1. `inventario-service` (puerto 8082): productos, stock por sucursal y movimientos.
2. `usuarios-service` (puerto 8083): creación de cuentas por un ADMINISTRADOR, login con token Bearer (12 horas, guardado como hash SHA-256), edición de perfil, cambio de contraseña, recuperación con código de respaldo y cuatro roles (OPERADOR, ENCARGADO_BODEGA, GERENTE y ADMINISTRADOR). Contraseñas con BCrypt. Contratos en [`endpoints-usuarios.md`](endpoints-usuarios.md).

Son **dos aplicaciones Spring Boot independientes**, cada una con su propia base de datos PostgreSQL. Se ejecutan primero localmente y, después, en Render Free, con PostgreSQL de Neon Free.

## Pendiente de integración

- **`inventario-service` no valida tokens ni roles todavía.** Hoy registra `OPERADOR_DEMO` y sus endpoints están abiertos. Esto debe resolverse antes de cualquier uso público.
- **Propuesta por decidir (no implementada):** que inventario reciba el `Authorization: Bearer ...` de Android y lo valide consultando `GET /api/usuarios/perfil` de usuarios-service, que devuelve el rol del usuario. Es simple, pero hace que inventario dependa de que usuarios esté disponible. Otras opciones (por ejemplo tokens firmados) requieren más cambios.
- Los permisos propios de cada rol sobre el inventario (qué puede hacer un OPERADOR, un ENCARGADO_BODEGA o un GERENTE) aún no están definidos; hoy usuarios-service solo distingue ADMINISTRADOR del resto.
- Pantalla de login y de recuperación en Android.
- Recuperación por correo electrónico: no está implementada. La versión actual usa un código de respaldo que el usuario debe generar y guardar antes de olvidar la contraseña.

## Fuente de verdad

La base PostgreSQL del servidor será la fuente principal del inventario compartido. Room permanece local, pero su sincronización requerirá una estrategia que todavía no se implementó. No asumir que un `Flow` de Room sincroniza automáticamente con el backend.

## Contrato de inventario

`POST /api/movimientos` espera:

```json
{"tipo":"ENTRADA","productoId":"P1","sucursalId":"S1","cantidad":2}
```

Y devuelve un objeto Movimiento con `stockAnterior`, `stockNuevo`, tipo, cantidad y fecha. El DTO de entrada no incluye `usuarioId` confiable: en esta etapa se usa `OPERADOR_DEMO` y más adelante se obtendrá del usuario autenticado en el servidor.