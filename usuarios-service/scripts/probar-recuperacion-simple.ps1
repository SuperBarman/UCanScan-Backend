# Prueba de integracion para PowerShell 5.1. NO usa correo ni Mailpit.
$ErrorActionPreference = 'Stop'
$base = 'http://localhost:8083'
$correo = 'recuperacion-' + [Guid]::NewGuid().ToString('N').Substring(0, 8) + '@ucanscan.local'
$claveVieja = 'ClaveInicial2026!'
$claveNueva = 'ClaveNueva2026!'

function Enviar-Json([string] $url, [hashtable] $datos, [hashtable] $headers = @{}) {
    $json = $datos | ConvertTo-Json -Compress
    Invoke-RestMethod -Uri $url -Method Post -Headers $headers -ContentType 'application/json' -Body $json
}

function Esperar-ErrorHttp([scriptblock] $accion, [int] $codigo) {
    try {
        & $accion | Out-Null
        throw "Se esperaba HTTP $codigo, pero la solicitud fue aceptada"
    } catch {
        $respuesta = $_.Exception.Response
        if ($null -eq $respuesta -or [int]$respuesta.StatusCode -ne $codigo) { throw }
    }
}

Write-Host 'UCanScan - recuperacion simplificada'
$salud = Invoke-RestMethod "$base/api/usuarios/salud"
if ($salud.estado -ne 'OK') { throw 'El servidor no responde' }
Write-Host 'OK: servicio responde'


# Las cuentas solo puede crearlas el administrador.
$correoAdmin = (Read-Host 'Correo de ADMINISTRADOR').Trim()
$claveSegura = Read-Host 'Contrasena ADMINISTRADOR (oculta)' -AsSecureString
$puntero = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($claveSegura)
try { $claveAdmin = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($puntero) }
finally { [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($puntero) }
try {
    $inicioAdmin = @{ correo = $correoAdmin; contrasena = $claveAdmin } | ConvertTo-Json
    $sesionAdmin = Invoke-RestMethod -Uri "$base/api/usuarios/login" -Method Post -ContentType 'application/json' -Body $inicioAdmin
} finally {
    $claveAdmin = $null
    $inicioAdmin = $null
}
if ($sesionAdmin.usuario.rol -ne 'ADMINISTRADOR') { throw 'La cuenta debe ser ADMINISTRADOR' }
$headerAdmin = @{ Authorization = "Bearer $($sesionAdmin.token)" }

$registro = Enviar-Json "$base/api/usuarios/admin/crear" @{
    nombre = 'Usuario de recuperacion'; correo = $correo; contrasena = $claveVieja; rol = 'OPERADOR'
} $headerAdmin
if ($registro.rol -ne 'OPERADOR') { throw 'Registro incorrecto' }
Write-Host 'OK: usuario registrado'

$login = Enviar-Json "$base/api/usuarios/login" @{ correo = $correo; contrasena = $claveVieja }
$headers = @{ Authorization = "Bearer $($login.token)" }

# Solo un usuario autenticado puede generar el codigo que debe guardar.
$generado = Invoke-RestMethod -Uri "$base/api/usuarios/recuperacion/generar" -Method Post -Headers $headers
if (-not $generado.codigo) { throw 'No se genero el codigo de respaldo' }
Write-Host 'OK: codigo creado con una sesion autenticada (se muestra una sola vez)'

# Cerramos sesion; recuperar ya no necesita token de acceso.
Invoke-RestMethod -Uri "$base/api/usuarios/logout" -Method Post -Headers $headers | Out-Null

Enviar-Json "$base/api/usuarios/recuperacion/restablecer" @{
    correo = $correo; codigo = $generado.codigo; nuevaContrasena = $claveNueva
} | Out-Null
Write-Host 'OK: clave restablecida usando el codigo guardado'

Esperar-ErrorHttp {
    Enviar-Json "$base/api/usuarios/login" @{ correo = $correo; contrasena = $claveVieja }
} 401
Write-Host 'OK: clave anterior rechazada (HTTP 401)'

$loginNuevo = Enviar-Json "$base/api/usuarios/login" @{ correo = $correo; contrasena = $claveNueva }
if (-not $loginNuevo.token) { throw 'La clave nueva no funciona' }
Write-Host 'OK: login con la nueva contrasena'

Esperar-ErrorHttp {
    Enviar-Json "$base/api/usuarios/recuperacion/restablecer" @{
        correo = $correo; codigo = $generado.codigo; nuevaContrasena = 'OtraClave2026!'
    }
} 400
Write-Host 'OK: codigo usado no se puede reutilizar (HTTP 400)'

Write-Host 'TODAS LAS PRUEBAS DE RECUPERACION PASARON'
Write-Host 'Nota: los datos ficticios de prueba permanecen en PostgreSQL local.'
