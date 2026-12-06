# UCanScan: arranque local de usuarios-service y creacion opcional del primer administrador.
# Las credenciales se solicitan sin mostrarlas ni guardarlas en archivos.
$ErrorActionPreference = 'Stop'

$correo = (Read-Host 'Correo de administrador para pruebas (usa un correo de ejemplo nuevo)').Trim()
if ($correo -notmatch '^[^\s@]+@[^\s@]+\.[^\s@]+$') {
    throw 'Ingresa un correo con formato valido.'
}

$claveSegura = Read-Host 'Contrasena administrador (minimo 12 caracteres, no se mostrara)' -AsSecureString
$puntero = [Runtime.InteropServices.Marshal]::SecureStringToBSTR($claveSegura)
try {
    $env:ADMIN_PASSWORD = [Runtime.InteropServices.Marshal]::PtrToStringBSTR($puntero)
} finally {
    [Runtime.InteropServices.Marshal]::ZeroFreeBSTR($puntero)
}
if ($env:ADMIN_PASSWORD.Length -lt 12) {
    Remove-Item Env:ADMIN_PASSWORD -ErrorAction SilentlyContinue
    throw 'La contrasena debe tener al menos 12 caracteres.'
}
$env:ADMIN_EMAIL = $correo
$directorio = (Resolve-Path (Join-Path $PSScriptRoot '..')).Path
Push-Location $directorio
try {
    Write-Host 'Iniciando usuarios-service en http://localhost:8083 ...'
    Write-Host 'Deja esta ventana abierta. Abre otra terminal para ejecutar probar-roles.ps1.'
    Write-Host 'Si el correo ya existe, la aplicacion NO modifica su rol ni su contrasena.'
    & mvn spring-boot:run
} finally {
    Remove-Item Env:ADMIN_PASSWORD -ErrorAction SilentlyContinue
    Remove-Item Env:ADMIN_EMAIL -ErrorAction SilentlyContinue
    Pop-Location
}
