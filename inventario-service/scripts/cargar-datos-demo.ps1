# Carga DEMO segura: agrega productos y filas de stock que falten.
# No borra registros ni modifica las cantidades que ya existan.
# Ejecutar SOLO con Spring Boot local en puerto 8082.
param([string]$BaseUrl = "http://localhost:8082")

$ErrorActionPreference = "Stop"
$BaseUrl = $BaseUrl.TrimEnd('/')
if ($BaseUrl -notmatch '^http://(localhost|127\.0\.0\.1):8082$') {
    throw "Solo se permite probar el backend local en localhost:8082."
}

function Guardar-Json {
    param([string]$Metodo, [string]$Ruta, [hashtable]$Datos)
    $json = $Datos | ConvertTo-Json -Compress
    Invoke-RestMethod -Uri "$BaseUrl$Ruta" -Method $Metodo -ContentType 'application/json' -Body $json -ErrorAction Stop
}

# Productos del catalogo ficticio utilizado por la app Android.
$productosDemo = @(
    @{ id='P1'; codigoBarras='DEMO-001'; nombre='Teclado USB'; categoria='Perifericos' }
    @{ id='P2'; codigoBarras='DEMO-002'; nombre='Mouse inalambrico'; categoria='Perifericos' }
    @{ id='P3'; codigoBarras='DEMO-003'; nombre='Monitor 24 pulgadas'; categoria='Pantallas' }
)

$stockDemo = @(
    @{ productoId='P1'; sucursalId='S1'; cantidad=12; stockMinimo=5 }
    @{ productoId='P1'; sucursalId='S2'; cantidad=2; stockMinimo=5 }
    @{ productoId='P2'; sucursalId='S1'; cantidad=4; stockMinimo=5 }
    @{ productoId='P2'; sucursalId='S2'; cantidad=15; stockMinimo=5 }
    @{ productoId='P3'; sucursalId='S1'; cantidad=0; stockMinimo=3 }
    @{ productoId='P3'; sucursalId='S2'; cantidad=9; stockMinimo=3 }
)

$salud = Invoke-RestMethod "$BaseUrl/api/salud" -ErrorAction Stop
if ($salud.estado -ne 'OK') { throw 'El backend no respondio correctamente.' }

$existentes = @(Invoke-RestMethod "$BaseUrl/api/productos" -ErrorAction Stop)
foreach ($p in $productosDemo) {
    if (@($existentes | Where-Object { $_.id -eq $p.id }).Count -eq 0) {
        $null = Guardar-Json -Metodo 'POST' -Ruta '/api/productos' -Datos $p
        Write-Host "CREADO producto $($p.id)" -ForegroundColor Green
    } else {
        Write-Host "EXISTE producto $($p.id): no se modifica" -ForegroundColor Cyan
    }
}

# El nuevo GET permite evitar sobrescribir cantidades existentes.
$existenciasActuales = @(Invoke-RestMethod "$BaseUrl/api/stock" -ErrorAction Stop)
foreach ($s in $stockDemo) {
    $hayFila = @($existenciasActuales | Where-Object {
        $_.productoId -eq $s.productoId -and $_.sucursalId -eq $s.sucursalId
    }).Count -gt 0
    if (-not $hayFila) {
        $ruta = "/api/stock/$($s.productoId)/$($s.sucursalId)"
        $null = Guardar-Json -Metodo 'PUT' -Ruta $ruta -Datos @{
            cantidad = $s.cantidad
            stockMinimo = $s.stockMinimo
        }
        Write-Host "CREADO stock $($s.productoId)/$($s.sucursalId): $($s.cantidad)" -ForegroundColor Green
    } else {
        Write-Host "EXISTE stock $($s.productoId)/$($s.sucursalId): no se modifica" -ForegroundColor Cyan
    }
}

Write-Host "Datos de demostracion revisados. Las cantidades existentes se conservaron." -ForegroundColor Green
