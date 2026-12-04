# UCanScan — backend (etapa 1)

**Objetivo:** agregar al repositorio Android existente dos microservicios Spring Boot, empezando por el de inventario.

Esta entrega contiene **un primer microservicio funcional propuesto** (`inventario-service`) y documentación para el servicio de usuarios. No sustituye ni modifica la carpeta `app/` existente. Está pensado para datos de prueba, no para producción.

## Estructura

- `inventario-service/`: Java 21, Spring Boot 4.2.0, Spring Web, Spring Data JPA, PostgreSQL.
- `docker-compose.yml`: PostgreSQL local opcional (requiere Docker Desktop).
- `docs/arquitectura.md`: mapa de responsabilidades.
- `docs/plan-etapas.md`: próximas etapas para la EFT.

## Requisitos

- JDK 21 (`java -version`).
- Maven 3.6.3 o superior (`mvn -version`) **o** abrir el proyecto Maven desde un IDE que incluya Maven.
- Docker Desktop con Docker Compose (para la base de datos local). Alternativamente, PostgreSQL local instalado con base y usuario equivalentes.
- Internet solo para descargar dependencias en el primer arranque.

## En tu Windows (PowerShell)

Primero, copia la carpeta `backend` de este ZIP **dentro de la raíz de UCanScan**, al mismo nivel que `app`.

Desde la terminal de UCanScan:

```powershell
cd backend
docker compose up -d
cd inventario-service
mvn spring-boot:run
```

La app estará en `http://localhost:8082`. Para comprobar el servicio, abre en el navegador:

`http://localhost:8082/api/salud`

Debe responder con un JSON con `"estado":"OK"`.

Si `mvn` no se reconoce, falta instalar/configurar Maven. También puedes abrir `inventario-service/pom.xml` en IntelliJ IDEA o un IDE Maven. Los archivos de esta etapa no incluyen `mvnw.cmd`.

## Primera prueba real (PowerShell, en otra terminal)

```powershell
$base = 'http://localhost:8082'

# 1. Crear el teclado del catálogo
$producto = @{ id='P1'; codigoBarras='DEMO-001'; nombre='Teclado USB'; categoria='Perifericos' } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$base/api/productos" -ContentType 'application/json' -Body $producto

# 2. Crear el stock inicial en Sucursal Centro
$stock = @{ cantidad=12; stockMinimo=5 } | ConvertTo-Json
Invoke-RestMethod -Method Put -Uri "$base/api/stock/P1/S1" -ContentType 'application/json' -Body $stock

# 3. Registrar una ENTRADA de 2 teclados
$movimiento = @{ tipo='ENTRADA'; productoId='P1'; sucursalId='S1'; cantidad=2 } | ConvertTo-Json
Invoke-RestMethod -Method Post -Uri "$base/api/movimientos" -ContentType 'application/json' -Body $movimiento

# 4. Comprobar 14 unidades y el historial
Invoke-RestMethod -Uri "$base/api/stock/P1/S1"
Invoke-RestMethod -Uri "$base/api/movimientos"
```

**Importante:** estos comandos son de prueba inicial y el primero creará P1 una sola vez; si los repites, el POST de producto devolverá conflicto. El PUT del stock vuelve a fijar la cantidad en 12. **No ejecutes estos comandos de inicialización en una base con stock real.**

## Endpoints de la etapa 1

| Método | Ruta | Acción |
|---|---|---|
| GET | `/api/salud` | Comprobar el backend |
| GET | `/api/productos` | Listar productos |
| POST | `/api/productos` | Crear producto |
| GET | `/api/stock/{productoId}/{sucursalId}` | Consultar stock |
| PUT | `/api/stock/{productoId}/{sucursalId}` | Crear o ajustar el stock inicial |
| GET | `/api/movimientos` | Listar historial |
| POST | `/api/movimientos` | Registrar ENTRADA / SALIDA / CONTEO |

El registro de movimientos se realiza con `@Transactional`. Se valida cantidad >= 0, la entrada y salida exigen > 0, la salida no puede superar el stock disponible y la entrada no puede desbordar el entero. Las operaciones se protegen con bloqueo de fila para evitar conflictos al actualizar el mismo stock.

## Variables de entorno para nube (más adelante)

- `DB_URL`: URL JDBC de PostgreSQL, por ejemplo `jdbc:postgresql://HOST:5432/NOMBRE?sslmode=require`.
- `DB_USER`: usuario de PostgreSQL.
- `DB_PASSWORD`: contraseña de PostgreSQL (**secreto**, no subir al repositorio).
- `PORT`: puerto que proporciona Render.

El plan propuesto para la EFT es **Render Free + Neon Free**. Los servicios gratuitos de Render pueden suspenderse por inactividad y comparten un límite mensual de horas. Probar la reactivación y el límite de memoria antes de la defensa. No crear servicios de pago ni activar facturación automática.

## Estado de seguridad

**Este es un primer entregable para pruebas locales. Todavía no tiene autenticación, autorización, roles ni control de acceso en los endpoints.** Usar solo datos ficticios. No exponerlo con información sensible, ni presentarlo como producción. Antes del despliegue definitivo se agregará `usuarios-service`, validación de tokens y permisos del servidor. El campo `usuarioId` está fijado provisionalmente a `OPERADOR_DEMO` en el backend.

## Pruebas unitarias

Desde `backend/inventario-service`:

```powershell
mvn test
```

Incluye pruebas de ejemplo del servicio de movimientos (entrada correcta, salida insuficiente). Hay que ampliar la cobertura y desarrollar los test de Android exigidos por la EFT.

## Problemas frecuentes

- `Connection refused` en puerto 5432: PostgreSQL no está encendido o no coincide la configuración.
- Puerto 5432 ocupado: ya tienes PostgreSQL instalado; usa ese o cambia el mapeo de Docker.
- Puerto 8082 ocupado: cambia `PORT` para el backend.
- `mvn no se reconoce`: configurar Maven o usar un IDE Maven.
- En Android físico no uses `localhost` para apuntar al backend del PC; usa la IP del PC en la misma red o la URL pública HTTPS de Render más adelante. En emulador Android, normalmente el host PC es `10.0.2.2`.

**No borrar los datos de Room ni sustituir su repositorio todavía.** La integración Retrofit será una etapa posterior.
