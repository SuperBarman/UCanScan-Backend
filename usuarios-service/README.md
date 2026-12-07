# UCanScan - usuarios-service (primera etapa)

Segundo microservicio independiente de inventario-service, desarrollado en Java 21 y Spring Boot 4.2.0.

## Qué funciona en esta entrega

- Creación de cuentas exclusiva de ADMINISTRADOR, con selección de rol.
- Login real con contraseña protegida mediante BCrypt.
- Token Bearer aleatorio de 12 horas. En PostgreSQL se guarda solamente su hash SHA-256.
- Perfil privado, edición del nombre, cambio de contraseña y cierre de sesión.
- Cuatro roles: OPERADOR, ENCARGADO_BODEGA, GERENTE y ADMINISTRADOR.
- Cambio de roles permitido exclusivamente a ADMINISTRADOR.
- Creación opcional de un primer administrador con ADMIN_EMAIL y ADMIN_PASSWORD.
- Pruebas unitarias JUnit/Mockito y script de integración.

## Aún pendiente

- Recuperación de contraseñas por correo con token de un solo uso (no se simula con un endpoint inseguro).
- Integración de la pantalla Login de Android y protección de inventario-service.
- Despliegue de usuarios-service a Neon y Render.
- Comprobación de todos los roles y sus reglas finales.

## Ejecutar localmente

Desde `D:\UcanScan_backend`:

```powershell
docker compose -f docker-compose.usuarios.yml up -d
cd .\usuarios-service
mvn clean test
mvn spring-boot:run
```

Con Spring Boot encendido, en otra terminal:

```powershell
cd D:\UcanScan_backend
.\usuarios-service\scripts\probar-usuarios.ps1
```

Base de datos: PostgreSQL en Docker, puerto 5433 de Windows. Servicio de usuarios: puerto 8083.
La contraseña de Docker es solo para desarrollo local.

## Contrato API

| Método | Ruta | Protección |
|---|---|---|
| GET | `/api/usuarios/salud` | Pública |
| POST | `/api/usuarios/registro` | Solo ADMINISTRADOR (compatibilidad, rol OPERADOR) |
| POST | `/api/usuarios/admin/crear` | Solo ADMINISTRADOR; rol seleccionado |
| GET | `/api/usuarios/admin/lista` | Solo ADMINISTRADOR |
| POST | `/api/usuarios/login` | Pública |
| GET | `/api/usuarios/perfil` | Bearer |
| PUT | `/api/usuarios/perfil` | Bearer |
| POST | `/api/usuarios/cambiar-clave` | Bearer |
| POST | `/api/usuarios/logout` | Bearer |
| PUT | `/api/usuarios/admin/{id}/rol` | Solo ADMINISTRADOR |

Ejemplo de registro antiguo (ahora requiere token ADMINISTRADOR):

```json
{"nombre":"Usuario de prueba","correo":"usuario@ejemplo.cl","contrasena":"ClaveSegura2026!"}
```

Ejemplo de login: POST `/api/usuarios/login`

```json
{"correo":"usuario@ejemplo.cl","contrasena":"ClaveSegura2026!"}
```

Respuesta: `token`, `tipo`, `expiraEn`, `usuario` (id, nombre, correo, rol). En el cliente enviar:

```
Authorization: Bearer TOKEN_RECIBIDO
```

Para editar perfil: PUT `/api/usuarios/perfil`

```json
{"nombre":"Nombre actualizado"}
```

Cambiar clave: POST `/api/usuarios/cambiar-clave`

```json
{"actual":"ClaveSegura2026!","nueva":"ClaveNueva2026!"}
```

Solo administrador: PUT `/api/usuarios/admin/UUID/rol`

```json
{"rol":"GERENTE"}
```

## Primer administrador

Crear un administrador inicial requiere definir ANTES de arrancar el servicio dos variables de entorno:
`ADMIN_EMAIL` (correo no utilizado) y `ADMIN_PASSWORD` (mínimo 12 caracteres).
Si ya existe el correo, no se cambia el rol de esa cuenta. Después del primer arranque, retirar esas variables.
No hay cuentas administradoras predeterminadas ni contraseñas en el código.

## Seguridad y entrega

No publicar contraseñas, tokens ni cadenas de Neon. No utilizar cuentas reales en demostraciones.
El servicio de inventario todavía requiere proteger sus endpoints de escritura: la seguridad de usuarios-service no la protege automáticamente.
No subir `target/`, `.env` ni archivos de claves al repositorio.
