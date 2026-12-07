# UCanScan - usuarios-service: endpoints y JSON

Base local: `http://localhost:8083` (emulador Android: `http://10.0.2.2:8083/`).
Todas las rutas empiezan con `/api/usuarios`. Cuerpos y respuestas en JSON (`Content-Type: application/json`).

Los ejemplos usan datos ficticios. No publicar contrasenas, tokens ni codigos reales.

## Roles

`OPERADOR`, `ENCARGADO_BODEGA`, `GERENTE`, `ADMINISTRADOR`.

Estado actual de los permisos: el servicio solo distingue entre **ADMINISTRADOR** (gestion de cuentas y roles) y el resto de usuarios autenticados. Los permisos propios de OPERADOR, ENCARGADO_BODEGA y GERENTE sobre el inventario se aplicaran cuando `inventario-service` valide los tokens.

## Autenticacion

1. `POST /login` entrega un `token`.
2. En las rutas protegidas se envia: `Authorization: Bearer TOKEN_RECIBIDO`.
3. El token dura 12 horas. Se invalida con `/logout`, `/cambiar-clave` o `/recuperacion/restablecer`.

## Resumen

| Metodo | Ruta | Acceso |
|---|---|---|
| GET | `/salud` | Publico |
| POST | `/login` | Publico |
| POST | `/recuperacion/restablecer` | Publico (con codigo de respaldo) |
| GET | `/perfil` | Cualquier usuario autenticado |
| PUT | `/perfil` | Cualquier usuario autenticado |
| POST | `/cambiar-clave` | Cualquier usuario autenticado |
| POST | `/logout` | Cualquier usuario autenticado |
| POST | `/recuperacion/generar` | Cualquier usuario autenticado |
| POST | `/registro` | Solo ADMINISTRADOR (crea OPERADOR) |
| POST | `/admin/crear` | Solo ADMINISTRADOR (elige rol) |
| GET | `/admin/lista` | Solo ADMINISTRADOR |
| PUT | `/admin/{id}/rol` | Solo ADMINISTRADOR |

## Salud

`GET /api/usuarios/salud` -> `200`

```json
{ "servicio": "usuarios", "estado": "OK" }
```

## Login

`POST /api/usuarios/login`

```json
{ "correo": "usuario@ejemplo.cl", "contrasena": "ClaveSegura2026!" }
```

Respuesta `200`:

```json
{
  "token": "TOKEN_ALEATORIO_DE_43_CARACTERES",
  "tipo": "Bearer",
  "expiraEn": "2026-12-08T13:00:00Z",
  "usuario": {
    "id": "7b1c1e0a-3f4d-4f6e-9a55-2d5d8f0e1a11",
    "nombre": "Usuario de prueba",
    "correo": "usuario@ejemplo.cl",
    "rol": "OPERADOR"
  }
}
```

Errores: `401` correo o contrasena incorrectos (mismo mensaje en ambos casos), `400` datos invalidos, `429` demasiados intentos fallidos.

Limite de intentos: tras **5 intentos fallidos seguidos** con el mismo correo, ese correo queda bloqueado **15 minutos** y devuelve `429` incluso con la contrasena correcta. Un login correcto reinicia el contador. Tambien cuentan los correos que no existen. El contador vive en memoria: se reinicia si el servicio se reinicia.

## Perfil

`GET /api/usuarios/perfil` (Bearer) -> `200`

```json
{
  "id": "7b1c1e0a-3f4d-4f6e-9a55-2d5d8f0e1a11",
  "nombre": "Usuario de prueba",
  "correo": "usuario@ejemplo.cl",
  "rol": "OPERADOR"
}
```

`PUT /api/usuarios/perfil` (Bearer). Solo se edita el nombre (2 a 80 caracteres).

```json
{ "nombre": "Nombre actualizado" }
```

Respuesta `200`: el mismo objeto de usuario con el nombre nuevo.

## Cambiar contrasena

`POST /api/usuarios/cambiar-clave` (Bearer)

```json
{ "actual": "ClaveSegura2026!", "nueva": "ClaveNueva2026!" }
```

Respuesta `204` sin cuerpo. Cierra todas las sesiones: hay que volver a iniciar sesion.
Errores: `400` si la contrasena actual es incorrecta o la nueva no cumple 8 a 72 caracteres.

## Cerrar sesion

`POST /api/usuarios/logout` (Bearer, sin cuerpo) -> `204`.

## Recuperacion de contrasena (codigo de respaldo)

Esta version no usa correo. El usuario genera un codigo **mientras tiene sesion** y lo guarda. Si olvida la contrasena, lo usa para crear una nueva.

`POST /api/usuarios/recuperacion/generar` (Bearer, sin cuerpo) -> `200`

```json
{ "codigo": "CODIGO_ALEATORIO_QUE_DEBE_GUARDARSE", "expiraEn": "2027-01-06T12:00:00Z" }
```

El codigo se muestra una sola vez, dura 30 dias, sirve una sola vez y generar otro invalida el anterior. El servidor solo guarda su hash.

`POST /api/usuarios/recuperacion/restablecer` (publico)

```json
{
  "correo": "usuario@ejemplo.cl",
  "codigo": "CODIGO_GUARDADO_POR_EL_USUARIO",
  "nuevaContrasena": "OtraClave2026!"
}
```

Respuesta `204` sin cuerpo. Cierra las sesiones anteriores.
Error: `400` con `{"error":"Codigo invalido o vencido"}` (mismo mensaje si el correo no existe, el codigo es incorrecto, ya se uso o vencio).

Limitacion: si el usuario nunca genero un codigo, no puede recuperar la cuenta por si mismo; un ADMINISTRADOR debera crear una cuenta nueva o gestionar el caso.

## Administracion (solo ADMINISTRADOR)

`POST /api/usuarios/admin/crear` -> `201`

```json
{
  "nombre": "Maria Bodega",
  "correo": "maria@ejemplo.cl",
  "contrasena": "ClaveSegura2026!",
  "rol": "ENCARGADO_BODEGA"
}
```

Respuesta: objeto de usuario. Error `409` si el correo ya existe.

`POST /api/usuarios/registro` -> `201`. Igual que el anterior pero sin campo `rol`; la cuenta siempre se crea como `OPERADOR`.

```json
{ "nombre": "Usuario de prueba", "correo": "usuario@ejemplo.cl", "contrasena": "ClaveSegura2026!" }
```

`GET /api/usuarios/admin/lista` -> `200`, arreglo ordenado por nombre:

```json
[
  { "id": "7b1c1e0a-3f4d-4f6e-9a55-2d5d8f0e1a11", "nombre": "Maria Bodega", "correo": "maria@ejemplo.cl", "rol": "ENCARGADO_BODEGA" }
]
```

`PUT /api/usuarios/admin/{id}/rol` -> `200`, devuelve el usuario actualizado. `404` si el id no existe. `409` si se intenta quitar el rol ADMINISTRADOR a la ultima cuenta que lo tiene (`{"error":"Debe existir al menos un administrador"}`).

```json
{ "rol": "GERENTE" }
```

## Validaciones

| Campo | Regla |
|---|---|
| nombre | obligatorio, 2 a 80 caracteres |
| correo | obligatorio, formato de correo, maximo 190 caracteres; se guarda en minusculas |
| contrasena / nueva / nuevaContrasena | obligatoria, 8 a 72 caracteres |
| rol | obligatorio, uno de los 4 valores |

## Formato de errores

Todos los errores devuelven `{ "error": "mensaje" }`.

| Codigo | Cuando | Ejemplo |
|---|---|---|
| 400 | Datos invalidos o codigo de recuperacion incorrecto | `{"error":"Revise los datos enviados"}` |
| 401 | Falta token, es invalido o vencio | `{"error":"Se requiere iniciar sesion"}` |
| 403 | El rol no tiene permiso | `{"error":"No tiene permisos para esta operacion"}` |
| 404 | Usuario no existe | `{"error":"Usuario no encontrado"}` |
| 409 | Correo duplicado, o quitar el rol al ultimo administrador | `{"error":"Correo ya registrado"}` |
| 429 | Demasiados intentos de login fallidos | `{"error":"Demasiados intentos fallidos. Intente nuevamente mas tarde"}` |

## Seguridad

- Contrasenas guardadas con BCrypt. Nunca se devuelven.
- Tokens y codigos de recuperacion se guardan solo como hash SHA-256.
- No existen cuentas por defecto. El primer ADMINISTRADOR se crea con las variables de entorno `ADMIN_EMAIL` y `ADMIN_PASSWORD` (minimo 12 caracteres), que deben retirarse despues del primer arranque.
- Variables de base de datos: `DB_URL`, `DB_USER`, `DB_PASSWORD`. No subirlas a GitHub.
