# Base de integracion para compañeros — UCanScan

## Repositorios

- Android: `https://github.com/SuperBarman/UCanScan`
- Backend: `https://github.com/SuperBarman/UCanScan-Backend`

## Entorno local

1. Docker Desktop encendido.
2. En `D:\UcanScan_backend`: `docker start ucanscan-postgres-local` si el contenedor ya existe; en una instalacion nueva usar `docker compose up -d` desde la carpeta del backend.
3. En `D:\UcanScan_backend\inventario-service`: `mvn spring-boot:run` (solo una instancia, puerto 8082).
4. Verificar `http://localhost:8082/api/salud` y `http://localhost:8082/api/stock`.
5. Contrato completo en [`endpoints-inventario.md`](endpoints-inventario.md).

## Trabajo en paralelo

**Compañero Android**: conectar `GET /api/stock` y `POST /api/movimientos` con Retrofit y ViewModel, mostrar errores del backend. No sobrescribir el stock remoto desde Room. Para emulador usar `10.0.2.2:8082`, para nube HTTPS. Trabajar en una rama nueva de frontend partiendo de la version con Retrofit ya integrada.

**Compañero Usuarios**: crear `usuarios-service` independiente en el mismo repositorio backend para login, registro, recuperacion de contrasena, edicion de perfil y cuatro roles. Definir contratos HTTP y seguridad. No modificar clases de `inventario-service` sin coordinarlo.

**Coordinacion**: evitar commits directos a `main`; usar ramas, Pull Requests y revisar `mvn test` y el script HTTP antes de fusionar. No publicar credenciales ni datos reales.

## Limitaciones actuales

- El backend de inventario aun no valida identidad ni rol; `usuarioId` es fijo (`OPERADOR_DEMO`).
- `GET /api/stock` lista todas las existencias, pero aun no hay CRUD completo de productos y sucursales.
- Room no se sincroniza automaticamente con PostgreSQL.
- Los scripts HTTP son pruebas de integracion; no reemplazan la cobertura de pruebas Android requerida por la EFT.
