# Contrato HTTP — Inventario UCanScan (Etapa base)

Base local: `http://localhost:8082` desde PowerShell en el PC, o `http://10.0.2.2:8082` **desde el emulador Android**. El servidor actualmente trabaja solo con datos ficticios y **no tiene autenticacion**.

## Rutas disponibles

| Metodo | Ruta | Cuerpo JSON | Respuesta / proposito |
|---|---|---|---|
| GET | `/api/salud` | — | `{ "servicio": "inventario", "estado": "OK" }` |
| GET | `/api/productos` | — | Lista de productos |
| POST | `/api/productos` | ProductoRequest | Crea producto (`201`); duplicado/regla de negocio: `400` |
| **GET** | **`/api/stock`** | — | **Lista todas las filas de stock (todas las sucursales)** |
| GET | `/api/stock/{productoId}/{sucursalId}` | — | Consulta una fila (`404` si no existe) |
| PUT | `/api/stock/{productoId}/{sucursalId}` | StockRequest | Crea o **sobrescribe** la cantidad y minimo de esa fila |
| GET | `/api/movimientos` | — | Lista historial, mas recientes primero |
| POST | `/api/movimientos` | MovimientoRequest | Registra entrada/salida/conteo (`201`) y actualiza stock |

**La nueva ruta es `GET /api/stock`.** La aplicacion Android puede pedir una sola lista y filtrarla segun sucursal (`S1`/`S2`) y producto. **El orden de la lista no esta garantizado.**

## JSON de solicitud y respuesta

### Crear producto: `POST /api/productos`

```json
{
  "id": "P2",
  "codigoBarras": "DEMO-002",
  "nombre": "Mouse inalambrico",
  "categoria": "Perifericos"
}
```

Respuesta: un objeto con esos mismos campos. `id`, `codigoBarras` y `nombre` son obligatorios.

### Listar productos: `GET /api/productos`

```json
[
  {
    "id": "P1",
    "codigoBarras": "DEMO-001",
    "nombre": "Teclado USB",
    "categoria": "Perifericos"
  }
]
```

### Listar existencias: `GET /api/stock`

Ejemplo ilustrativo (cantidades reales dependen de la base):

```json
[
  { "productoId": "P1", "sucursalId": "S1", "cantidad": 14, "stockMinimo": 5 },
  { "productoId": "P1", "sucursalId": "S2", "cantidad": 2, "stockMinimo": 5 }
]
```

Si la tabla no contiene datos, la respuesta es `[]`.

### Consultar una fila: `GET /api/stock/P1/S1`

```json
{ "productoId": "P1", "sucursalId": "S1", "cantidad": 14, "stockMinimo": 5 }
```

### Definir una fila: `PUT /api/stock/P1/S1`

```json
{ "cantidad": 12, "stockMinimo": 5 }
```

**Cuidado:** este `PUT` establece `cantidad = 12`, incluso si antes el stock era 14. Se usa para inicializar o corregir inventario por una via administrativa; **no utilizar para registrar entradas/salidas** desde la app. Para ello esta `POST /api/movimientos`.

### Registrar entrada: `POST /api/movimientos`

```json
{ "tipo": "ENTRADA", "productoId": "P1", "sucursalId": "S1", "cantidad": 2 }
```

Respuesta de ejemplo:

```json
{
  "id": "identificador-uuid-generado",
  "productoId": "P1",
  "sucursalId": "S1",
  "usuarioId": "OPERADOR_DEMO",
  "tipo": "ENTRADA",
  "cantidad": 2,
  "fechaMillis": 1796404787266,
  "stockAnterior": 12,
  "stockNuevo": 14
}
```

`tipo` admite `ENTRADA`, `SALIDA` y `CONTEO`. La cantidad debe ser un entero no negativo; ENTRADA y SALIDA exigen una cantidad mayor a cero; SALIDA no puede exceder el stock disponible. CONTEO reemplaza la cantidad actual por la contada. Entrada y salida no crean stock si no existe su fila. El backend protege el registro en una transaccion para guardar movimiento y stock juntos.

### Errores de negocio

Para una salida de 20 cuando solo hay 14, la API devuelve **HTTP 400** y:

```json
{ "mensaje": "Stock insuficiente." }
```

Para una fila de stock que no existe, devuelve **HTTP 404** y:

```json
{ "mensaje": "No existe stock para producto y sucursal." }
```

**No hay endpoints DELETE/PUT de productos, ni CRUD de sucursales, ni autorizacion por usuario en esta etapa.** El servicio de usuarios y el resto del CRUD pertenecen a las tareas posteriores. No usar este backend sin autenticacion en produccion.

## Regla para el frontend

La **fuente oficial** del stock compartido sera PostgreSQL via esta API. Room queda en el celular como almacenamiento local, pero **no se sincroniza automaticamente**. Los compañeros no deben usar Room para escribir las cantidades oficiales ni utilizar `PUT` del stock como sustituto de una entrada/salida.
