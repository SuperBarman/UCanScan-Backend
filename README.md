# UCanScan — Backend

Repositorio exclusivo de servicios Spring Boot para el proyecto **UCanScan**. El frontend Android vive en [SuperBarman/UCanScan](https://github.com/SuperBarman/UCanScan).

## Estructura

```text
UCanScan-Backend/
├── inventario-service/           # Spring Boot, Java 21, puerto 8082
│   ├── src/
│   ├── scripts/                 # pruebas de integracion y datos ficticios
│   └── pom.xml
├── docs/
│   ├── endpoints-inventario.md  # contratos JSON para Android
│   ├── entrega-companeros.md    # instrucciones del equipo
│   ├── arquitectura.md
│   └── plan-etapas.md
├── docker-compose.yml           # PostgreSQL local
└── README.md
```

## Requisitos

- Java 21, Maven y Docker Desktop con Compose.
- El backend y Android son dos repositorios **separados**.

## Ejecutar en Windows (PowerShell)

Primero inicia PostgreSQL en `D:\UcanScan_backend`:

```powershell
# Si el contenedor ucanscan-postgres-local ya existe:
docker start ucanscan-postgres-local

# Solo en una instalacion NUEVA, desde la raiz:
# docker compose up -d
```

Despues inicia el servicio en otra terminal:

```powershell
cd D:\UcanScan_backend\inventario-service
mvn spring-boot:run
```

Si el puerto 8082 ya esta ocupado, revisa si el servicio ya esta ejecutandose; **no inicies dos instancias**.

Verifica la API desde otra terminal:

```powershell
Invoke-RestMethod http://localhost:8082/api/salud
Invoke-RestMethod http://localhost:8082/api/productos
Invoke-RestMethod http://localhost:8082/api/stock
```

## Endpoints y JSON

**Documento para Android:** [`docs/endpoints-inventario.md`](docs/endpoints-inventario.md).

La nueva ruta `GET /api/stock` lista todas las filas por sucursal. `GET /api/stock/P1/S1` consulta una fila. `POST /api/movimientos` registra ENTRADA, SALIDA o CONTEO con reglas de negocio.

## Scripts de prueba (solo backend local)

Desde la raiz `D:\UcanScan_backend`:

```powershell
# Carga los productos que faltan SIN pisar cantidades existentes
.\inventario-service\scripts\cargar-datos-demo.ps1

# Prueba API: crea un TEST aislado, entrada, listado y salida rechazada
.\inventario-service\scripts\probar-inventario.ps1
```

**Cada ejecucion de prueba deja registros ficticios TEST en la base.** No ejecutar scripts contra la nube. Ver [`inventario-service/scripts/README.md`](inventario-service/scripts/README.md).

## Pruebas unitarias Java

```powershell
cd D:\UcanScan_backend\inventario-service
mvn test
```

## Uso desde Android

En emulador: `http://10.0.2.2:8082/`. En telefono real: URL HTTPS del backend desplegado; `localhost` en el celular no apunta al PC. PostgreSQL es la fuente oficial del inventario; Room es almacenamiento local sin sincronizacion automatica.

## Seguridad y estado de la EFT

**Solo prototipo academico.** Este microservicio todavia no autentica usuarios ni aplica roles. `usuarioId = OPERADOR_DEMO`. No exponer endpoints abiertos con datos reales. Nunca subir contrasenas, claves privadas ni valores secretos a GitHub.

Proximos pasos: `usuarios-service` (registro, login, perfil, recuperacion y 4 roles), CRUD completo, Retrofit de stock/movimientos, API externa, pruebas y cobertura Android, backend en Render/Neon, APK firmado.
