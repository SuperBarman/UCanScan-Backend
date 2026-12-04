# Arquitectura UCanScan (propuesta de EFT)

```text
ANDROID (Kotlin + Compose)
  Screens -> ViewModel -> Repository -> Retrofit -> HTTP/JSON
                                                   |
                                      Spring Boot (Inventario Service)
                                      Controller -> Service -> Repository JPA
                                                   |
                                               PostgreSQL

ANDROID sigue teniendo Room / SQLite para almacenamiento local.
```

## Servicios previstos

1. `inventario-service` (esta etapa): productos, stock por sucursal y movimientos.
2. `usuarios-service` (próxima etapa): registro, login, recuperación, edición de perfil y cuatro roles con permisos.

Los servicios serán **dos aplicaciones Spring Boot independientes**. Se ejecutarán primero localmente y, después, en Render Free, con PostgreSQL de Neon Free. Es necesario incorporar autorización real de servidor y validar la comunicación entre servicios antes de uso público.

## Fuente de verdad

La base PostgreSQL del servidor será la fuente principal del inventario compartido. Room permanece local, pero su sincronización requerirá una estrategia que todavía no se implementó. No asumir que un `Flow` de Room sincroniza automáticamente con el backend.

## Contrato de inventario

`POST /api/movimientos` espera:

```json
{"tipo":"ENTRADA","productoId":"P1","sucursalId":"S1","cantidad":2}
```

Y devuelve un objeto Movimiento con `stockAnterior`, `stockNuevo`, tipo, cantidad y fecha. El DTO de entrada no incluye `usuarioId` confiable: en esta etapa se usa `OPERADOR_DEMO` y más adelante se obtendrá del usuario autenticado en el servidor.
