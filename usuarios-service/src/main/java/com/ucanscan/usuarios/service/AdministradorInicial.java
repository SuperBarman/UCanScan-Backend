package com.ucanscan.usuarios.service;

import com.ucanscan.usuarios.model.Rol;
import com.ucanscan.usuarios.model.Usuario;
import com.ucanscan.usuarios.repository.UsuarioRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

@Component
public class AdministradorInicial implements ApplicationRunner {
    private final UsuarioRepository usuarios;
    private final PasswordEncoder claves;
    @Value("${app.admin.email:}") private String correo;
    @Value("${app.admin.password:}") private String contrasena;

    public AdministradorInicial(UsuarioRepository usuarios, PasswordEncoder claves) {
        this.usuarios = usuarios;
        this.claves = claves;
    }

    @Override
    @Transactional
    public void run(ApplicationArguments args) {
        if (correo == null || correo.isBlank() || contrasena == null || contrasena.length() < 12) {
            return; // No se crea una cuenta admin por defecto
        }
        String normalizado = UsuariosService.normalizarCorreo(correo);
        if (usuarios.existsByCorreoIgnoreCase(normalizado)) {
            return; // No elevar el rol de una cuenta existente
        }
        Usuario admin = new Usuario();
        admin.setNombre("Administrador UCanScan");
        admin.setCorreo(normalizado);
        admin.setClaveHash(claves.encode(contrasena));
        admin.setRol(Rol.ADMINISTRADOR);
        usuarios.save(admin);
    }
}
