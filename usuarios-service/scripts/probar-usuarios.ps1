$ErrorActionPreference = "Stop"
$base = "http://localhost:8083"
$correo = "prueba-" + [Guid]::NewGuid().ToString("N").Substring(0,8) + "@ucanscan.local"
$contrasena = "ClaveDemo2026!"

Write-Host "UCanScan - pruebas de usuarios"
$salud = Invoke-RestMethod "$base/api/usuarios/salud"
if ($salud.estado -ne "OK") { throw "No responde usuarios-service" }
Write-Host "OK: salud"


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

$registro = @{nombre="Usuario de prueba";correo=$correo;contrasena=$contrasena;rol="OPERADOR"} | ConvertTo-Json
$usuario = Invoke-RestMethod -Uri "$base/api/usuarios/admin/crear" -Method Post -Headers $headerAdmin -ContentType "application/json" -Body $registro
if ($usuario.rol -ne "OPERADOR") { throw "Error en rol inicial" }
Write-Host "OK: ADMINISTRADOR crea cuenta OPERADOR"

$login = @{correo=$correo;contrasena=$contrasena} | ConvertTo-Json
$sesion = Invoke-RestMethod -Uri "$base/api/usuarios/login" -Method Post -ContentType "application/json" -Body $login
if (-not $sesion.token) { throw "No hay token" }
Write-Host "OK: login entrega token"

$headers = @{Authorization="Bearer $($sesion.token)"}
$perfil = Invoke-RestMethod -Uri "$base/api/usuarios/perfil" -Headers $headers
if ($perfil.correo -ne $correo) { throw "Perfil incorrecto" }
Write-Host "OK: perfil protegido"

$edicion = @{nombre="Nombre actualizado"} | ConvertTo-Json
$perfilNuevo = Invoke-RestMethod -Uri "$base/api/usuarios/perfil" -Method Put -Headers $headers -ContentType "application/json" -Body $edicion
if ($perfilNuevo.nombre -ne "Nombre actualizado") { throw "Error actualizando nombre" }
Write-Host "OK: perfil actualizado"

Invoke-RestMethod -Uri "$base/api/usuarios/logout" -Method Post -Headers $headers | Out-Null
Write-Host "OK: sesion cerrada"
Write-Host "TODAS LAS PRUEBAS BASICAS DE USUARIOS PASARON"
