# UCanScan - Etapa 3 simplificada: recuperación de contraseña

## ¿Para qué sirve?

Permite restablecer una contraseña olvidada mediante un código de respaldo guardado previamente por el usuario. No necesita correos electrónicos, Mailpit ni configurar SMTP. Está pensado para una demostración académica.

## ¿Cómo funciona?

1. El usuario se registra e inicia sesión normalmente.
2. Mientras aún tiene acceso, pulsa **Generar código de respaldo** (o usa el endpoint correspondiente).
3. El backend genera un código aleatorio de 43 caracteres y lo devuelve **una sola vez**. El usuario debe guardarlo de forma privada.
4. Si olvida la contraseña, introduce su correo, el código guardado y una contraseña nueva.
5. Spring Boot comprueba el código, cambia la contraseña y cierra las sesiones anteriores.

El código dura **30 días**, solo funciona **una vez**, y el backend guarda únicamente el hash SHA-256. Si generas otro código, el anterior deja de servir. Las contraseñas se guardan mediante BCrypt.

**Limitación importante:** si el usuario no guardó un código antes de olvidar la contraseña, esta versión no ofrece recuperación autónoma. Haría falta implementar correo real o un proceso de soporte con verificación de identidad. No es un sustituto completo de un sistema de recuperación por correo para producción.

## Endpoints nuevos

### 1. Generar código

`POST /api/usuarios/recuperacion/generar`

Requiere encabezado `Authorization: Bearer TOKEN_DEL_LOGIN` y no requiere cuerpo JSON.

Respuesta de ejemplo (el código es ficticio):

```json
{"codigo":"CODIGO_ALEATORIO_QUE_DEBE_GUARDARSE","expiraEn":"2027-01-05T12:00:00Z"}
```

No compartas ni publiques el código.

### 2. Restablecer contraseña

`POST /api/usuarios/recuperacion/restablecer`

No requiere token de login. Ejemplo:

```json
{
  "correo": "usuario@ejemplo.cl",
  "codigo": "CODIGO_GUARDADO_POR_EL_USUARIO",
  "nuevaContrasena": "OtraClave2026!"
}
```

Éxito: HTTP 204 (sin contenido). Código incorrecto, usado o vencido: HTTP 400.

## Cómo probarlo en Android Studio

Desde `D:\UcanScan_backend`:

```powershell
docker compose -f docker-compose.usuarios.yml up -d
cd .\usuarios-service
mvn clean test
mvn spring-boot:run
```

Con el servidor funcionando, en **otra terminal**:

```powershell
cd D:\UcanScan_backend
.\usuarios-service\scripts\probar-recuperacion-simple.ps1
```

El script genera un usuario ficticio nuevo; no imprime el código secreto y verifica que la contraseña nueva funcione y el código no pueda reutilizarse.

## Archivos de esta etapa

- `model/Usuario.java`: dos columnas nuevas, hash y fecha de vencimiento del código.
- `dto/CodigoRecuperacionResponse.java`: respuesta del código generado.
- `dto/RestablecerConCodigoRequest.java`: formulario de recuperación.
- `service/RecuperacionSimpleService.java`: lógica, validaciones y cambio de contraseña.
- `controller/RecuperacionSimpleController.java`: dos endpoints nuevos.
- `security/SecurityConfig.java`: permite restablecer usando el código sin iniciar sesión.
- `src/test/.../RecuperacionSimpleServiceTest.java`: seis pruebas unitarias nuevas.
- `scripts/probar-recuperacion-simple.ps1`: prueba el flujo completo por HTTP.

## Seguridad y alcance

- La recuperación solo funciona con un código de respaldo generado tras iniciar sesión.
- No enviamos el código a correos ni lo publicamos en logs.
- No devuelve contraseñas ni permite restablecerlas por conocer solamente un correo.
- No expongas datos reales en demostraciones. Guarda los códigos fuera del repositorio.
- Recomendado para demostración: el backend local usa HTTP; al desplegar en Render utiliza HTTPS.
- Falta incorporar el formulario de recuperación en Android y demostrarlo desde el APK.
