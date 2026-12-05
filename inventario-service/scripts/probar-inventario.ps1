# UCanScan - Prueba de integracion HTTP del inventario.
# Requiere el microservicio de inventario en http://localhost:8082.
# Cada ejecucion crea un producto TEST nuevo; no borra ni reinicia registros existentes.
param(
    [string]$BaseUrl = "http://localhost:8082"
)

$ErrorActionPreference = "Stop"
$BaseUrl = $BaseUrl.TrimEnd('/')

# Por seguridad, esta prueba solo se ejecuta contra el backend local.
if ($BaseUrl -notmatch '^http://(localhost|127\.0\.0\.1):8082$') {
    throw "Este script solo permite http://localhost:8082 (o 127.0.0.1). No usar sobre la nube."
}

function Enviar-Json {
    param([string]$Metodo, [string]$Ruta, [hashtable]$Datos)
    $json = $Datos | ConvertTo-Json -Compress
    Invoke-RestMethod -Method $Metodo -Uri "$BaseUrl$Ruta" -ContentType "application/json" -Body $json -ErrorAction Stop
}

function Comprobar {
    param([bool]$Condicion, [string]$Mensaje)
    if (-not $Condicion) { throw "PRUEBA FALLIDA: $Mensaje" }
    Write-Host "OK: $Mensaje" -ForegroundColor Green
}

Write-Host "UCanScan - prueba de integracion de inventario"
$salud = Invoke-RestMethod "$BaseUrl/api/salud" -ErrorAction Stop
Comprobar ($salud.estado -eq "OK") "El backend responde"

# Evita conflictos si se ejecuta varias veces.
$sufijo = [Guid]::NewGuid().ToString("N").Substring(0, 8).ToUpperInvariant()
$id = "TEST-$sufijo"
$codigo = "DEMO-TEST-$sufijo"
$sucursal = "S1"

$producto = Enviar-Json -Metodo POST -Ruta '/api/productos' -Datos @{
    id = $id
    codigoBarras = $codigo
    nombre = "Teclado de prueba $sufijo"
    categoria = 'Perifericos'
}
Comprobar ($producto.id -eq $id) "Se creo un producto nuevo"

$lista = @(Invoke-RestMethod "$BaseUrl/api/productos" -ErrorAction Stop)
Comprobar (@($lista | Where-Object { $_.id -eq $id }).Count -eq 1) "GET devuelve el producto creado"

$stock = Enviar-Json -Metodo PUT -Ruta "/api/stock/$id/$sucursal" -Datos @{
    cantidad = 12
    stockMinimo = 5
}
Comprobar ($stock.cantidad -eq 12) "Stock inicial de 12 unidades"

# El endpoint nuevo debe incluir el registro de la sucursal S1.
$todosLosStocks = @(Invoke-RestMethod "$BaseUrl/api/stock" -ErrorAction Stop)
$filasDelProducto = @($todosLosStocks | Where-Object {
    $_.productoId -eq $id -and $_.sucursalId -eq $sucursal
})
Comprobar ($filasDelProducto.Count -eq 1) "GET /api/stock incluye el producto y su sucursal"

$entrada = Enviar-Json -Metodo POST -Ruta '/api/movimientos' -Datos @{
    tipo = 'ENTRADA'
    productoId = $id
    sucursalId = $sucursal
    cantidad = 2
}
Comprobar (($entrada.stockAnterior -eq 12) -and ($entrada.stockNuevo -eq 14)) "ENTRADA de 2: 12 a 14 unidades"

$stockFinal = Invoke-RestMethod "$BaseUrl/api/stock/$id/$sucursal" -ErrorAction Stop
Comprobar ($stockFinal.cantidad -eq 14) "GET confirma stock final de 14"

# Comprueba que el listado de stock tambien entrega la cantidad actualizada.
$todosLosStocks = @(Invoke-RestMethod "$BaseUrl/api/stock" -ErrorAction Stop)
$registroActualizado = @($todosLosStocks | Where-Object {
    $_.productoId -eq $id -and $_.sucursalId -eq $sucursal
})
Comprobar (($registroActualizado.Count -eq 1) -and ($registroActualizado[0].cantidad -eq 14)) "GET /api/stock devuelve las 14 unidades"

# Una salida de 20 debe fallar con HTTP 400 y no alterar stock ni historial.
$rechazado = $false
try {
    $null = Enviar-Json -Metodo POST -Ruta '/api/movimientos' -Datos @{
        tipo = 'SALIDA'
        productoId = $id
        sucursalId = $sucursal
        cantidad = 20
    }
} catch {
    if ($null -ne $_.Exception.Response -and [int]$_.Exception.Response.StatusCode -eq 400) {
        $rechazado = $true
    } else {
        throw
    }
}
Comprobar $rechazado "SALIDA de 20 rechazada con HTTP 400"

$stockTrasError = Invoke-RestMethod "$BaseUrl/api/stock/$id/$sucursal" -ErrorAction Stop
Comprobar ($stockTrasError.cantidad -eq 14) "Stock permanece en 14 tras el error"

$historial = @(Invoke-RestMethod "$BaseUrl/api/movimientos" -ErrorAction Stop)
$movimientosProducto = @($historial | Where-Object { $_.productoId -eq $id })
Comprobar ($movimientosProducto.Count -eq 1) "Solo existe el movimiento valido"

Write-Host "\nTODAS LAS PRUEBAS PASARON para el producto $id" -ForegroundColor Green
Write-Host "Nota: el producto de prueba y su movimiento permanecen en PostgreSQL para evidencia."
