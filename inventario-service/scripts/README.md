# Scripts para la API de inventario

Ambos se ejecutan desde la raiz del repositorio `D:\UcanScan_backend` con Spring Boot local encendido en `http://localhost:8082`.

## 1. Cargar datos de ejemplo sin resetear el stock

```powershell
.\inventario-service\scripts\cargar-datos-demo.ps1
```

Crea solo los productos y filas de stock que **todavia no existan**. Si `P1/S1` ya tiene 14 unidades, **seguira en 14**, no lo devuelve a 12. Define S1 = Centro y S2 = Norte como codigos de sucursal de ejemplo; esta etapa **no contiene una tabla ni API de sucursales**.

## 2. Pruebas de integracion HTTP

```powershell
.\inventario-service\scripts\probar-inventario.ps1
```

Comprueba la API, crea un registro `TEST-XXXXXXXX` unico, registra una entrada, comprueba `GET /api/stock`, rechaza una salida excesiva y verifica que el stock permanezca correcto. **Cada ejecucion deja ese producto y movimiento ficticios en PostgreSQL**; no borra ni resetea datos existentes.

Si PowerShell bloquea los archivos por politica de ejecucion:

```powershell
powershell -NoProfile -ExecutionPolicy Bypass -File .\inventario-service\scripts\probar-inventario.ps1
```

Los scripts aceptan solo `http://localhost:8082` (o `http://127.0.0.1:8082`): **no ejecutar en Render/Neon**.

## 3. Pruebas unitarias Java

```powershell
cd .\inventario-service
mvn test
```

Los scripts son pruebas de integracion de API. `mvn test` es una prueba unitaria; las pruebas de Android y su cobertura se realizan en el repositorio frontend por separado.
