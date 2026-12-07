# UCanScan - Comprueba HTTP 401, 403 y cuatro roles con datos ficticios.
# Requiere usuarios-service corriendo y un administrador creado al iniciar Spring Boot.
param(
    [string]$BaseUrl = 'http://localhost:8083'
)
$ErrorActionPreference = 'Stop'
$BaseUrl = $BaseUrl.TrimEnd('/')

function Obtener-EstadoHttp {
    param([string]$Ruta, [string]$Metodo = 'GET', [hashtable]$Cabeceras = @{}, [string]$Cuerpo = $null)
    $parametros = @{
        Uri = "$BaseUrl$Ruta"
        Method = $Metodo
        Headers = $Cabeceras
        UseBasicParsing = $true
        ErrorAction = 'Stop'
    }
    if ($Metodo -in @('POST', 'PUT', 'PATCH') -and -not [string]::IsNullOrWhiteSpace($Cuerpo)) {
        $parametros.ContentType = 'application/json'
        $parametros.Body = $Cuerpo
    }
    try {
        $resultado = Invoke-WebRequest @parametros
        return [int]$resultado.StatusCode
    } catch {
        if ($null -ne $_.Exception.Response) {
            return [int]$_.Exception.Response.StatusCode
        }
        throw
    }
}

function Comprobar {
    param([bool]$Condicion, [string]$Mensaje)
    if (-not $Condicion) { throw "FALLO: $Mensaje" }
    Write-Host "OK: $Mensaje"
}

$salud = Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/salud" -ErrorAction Stop
Comprobar ($salud.estado -eq 'OK') 'El microservicio de usuarios responde'

$estado = Obtener-EstadoHttp '/api/usuarios/perfil'
Comprobar ($estado -eq 401) 'Sin token, el perfil responde HTTP 401'

$correoAdmin = (Read-Host 'Correo del administrador creado al iniciar el servicio').Trim()
$claveAdminSegura = Read-Host 'Contrasena del administrador (oculta)' -AsSecureString
$puntero = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($claveAdminSegura)
try {
    $claveAdmin = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($puntero)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($puntero)
}
try {
    $jsonAdmin = @{ correo = $correoAdmin; contrasena = $claveAdmin } | ConvertTo-Json
} finally {
    $claveAdmin = $null
}
try {
    $sesionAdmin = Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/login" -Method Post -ContentType 'application/json' -Body $jsonAdmin -ErrorAction Stop
} catch {
    throw 'No se pudo iniciar sesion como ADMINISTRADOR. Comprueba las credenciales y que el servicio se inicio con ADMIN_EMAIL y ADMIN_PASSWORD.'
} finally {
    $jsonAdmin = $null
}
Comprobar ($sesionAdmin.usuario.rol -eq 'ADMINISTRADOR') 'Login del administrador devuelve rol ADMINISTRADOR'
$headerAdmin = @{ Authorization = "Bearer $($sesionAdmin.token)" }

$correoPrueba = 'roles-' + [guid]::NewGuid().ToString('N').Substring(0, 10) + '@ucanscan.local'
$clavePrueba = 'ClaveDemo2026!'
$registro = @{ nombre = 'Prueba de roles'; correo = $correoPrueba; contrasena = $clavePrueba; rol = 'OPERADOR' } | ConvertTo-Json

$estado = Obtener-EstadoHttp '/api/usuarios/registro' 'POST' @{} $registro
Comprobar ($estado -eq 401) 'El registro antiguo no permite crear cuentas sin token (HTTP 401)'
$estado = Obtener-EstadoHttp '/api/usuarios/admin/crear' 'POST' @{} $registro
Comprobar ($estado -eq 401) 'No se puede crear cuentas sin token (HTTP 401)'

$operador = Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/admin/crear" -Method Post -Headers $headerAdmin -ContentType 'application/json' -Body $registro -ErrorAction Stop
Comprobar ($operador.rol -eq 'OPERADOR') 'ADMINISTRADOR crea una cuenta OPERADOR'

$loginPrueba = @{ correo = $correoPrueba; contrasena = $clavePrueba } | ConvertTo-Json
$sesionOperador = Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/login" -Method Post -ContentType 'application/json' -Body $loginPrueba -ErrorAction Stop
$headerOperador = @{ Authorization = "Bearer $($sesionOperador.token)" }
$estado = Obtener-EstadoHttp '/api/usuarios/admin/crear' 'POST' $headerOperador $registro
Comprobar ($estado -eq 403) 'OPERADOR no puede crear cuentas (HTTP 403)'
$estado = Obtener-EstadoHttp '/api/usuarios/admin/lista' 'GET' $headerOperador
Comprobar ($estado -eq 403) 'OPERADOR no puede listar cuentas (HTTP 403)'

$cuentas = @(Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/admin/lista" -Headers $headerAdmin -ErrorAction Stop)
Comprobar (@($cuentas | Where-Object { $_.id -eq $operador.id }).Count -eq 1) 'ADMINISTRADOR puede ver las cuentas'

$modificacion = @{ rol = 'GERENTE' } | ConvertTo-Json
$estado = Obtener-EstadoHttp "/api/usuarios/admin/$($operador.id)/rol" 'PUT' $headerOperador $modificacion
Comprobar ($estado -eq 403) 'Un OPERADOR no puede cambiar roles (HTTP 403)'

foreach ($rol in @('ENCARGADO_BODEGA', 'GERENTE', 'OPERADOR')) {
    $jsonRol = @{ rol = $rol } | ConvertTo-Json
    $resultado = Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/admin/$($operador.id)/rol" -Method Put -Headers $headerAdmin -ContentType 'application/json' -Body $jsonRol -ErrorAction Stop
    Comprobar ($resultado.rol -eq $rol) "ADMINISTRADOR asigna rol $rol"
    $sesionActualizada = Invoke-RestMethod -Uri "$BaseUrl/api/usuarios/login" -Method Post -ContentType 'application/json' -Body $loginPrueba -ErrorAction Stop
    Comprobar ($sesionActualizada.usuario.rol -eq $rol) "Login refleja el rol $rol"
}

Write-Host ''
Write-Host 'TODAS LAS PRUEBAS DE ROLES PASARON'
Write-Host 'Nota: el usuario ficticio de prueba queda creado en la base que indica BaseUrl.'
Write-Host 'Pendiente: autorizacion por roles en inventario-service (es otro microservicio).'
