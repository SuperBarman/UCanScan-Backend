# Etapas posteriores a este starter

- [ ] Hacer funcionar `inventario-service` y PostgreSQL local.
- [ ] Añadir endpoints GET/PUT/DELETE restantes para CRUD de productos y sucursales.
- [ ] Crear `usuarios-service` separado: usuarios, roles (4), registro, login, recuperación, perfil.
- [ ] Autenticación real y autorización entre servicios (no confiar en roles enviados desde Android).
- [ ] Diseñar sincronización Android Room ↔ backend y comportamiento sin internet.
- [ ] Incorporar Retrofit en Android; reemplazar progresivamente datos demo, no romper pantallas.
- [ ] Consumir una API pública externa independiente y mostrar información útil en UI.
- [ ] Desplegar ambos servicios en Render Free y PostgreSQL en Neon Free.
- [ ] Ejecutar pruebas de frontend: 2 por cada uno de 4 componentes y >=80% de lógica cubierta.
- [ ] Generar el APK firmado y preparar PPT, evidencias de GitHub y Trello.
- [ ] Verificar acceso con Android en PC local y APK en móvil contra nube.

La publicación de este servicio inicial con endpoints abiertos no es adecuada para uso real. Agregar seguridad antes del despliegue final.
