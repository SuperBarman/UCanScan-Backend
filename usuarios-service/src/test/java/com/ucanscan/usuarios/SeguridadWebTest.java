package com.ucanscan.usuarios;

import com.ucanscan.usuarios.controller.RecuperacionSimpleController;
import com.ucanscan.usuarios.controller.UsuariosController;
import com.ucanscan.usuarios.dto.LoginResponse;
import com.ucanscan.usuarios.dto.UsuarioDto;
import com.ucanscan.usuarios.error.ErroresController;
import com.ucanscan.usuarios.model.Rol;
import com.ucanscan.usuarios.model.Sesion;
import com.ucanscan.usuarios.model.Usuario;
import com.ucanscan.usuarios.repository.SesionRepository;
import com.ucanscan.usuarios.security.SecurityConfig;
import com.ucanscan.usuarios.security.TokenUtil;
import com.ucanscan.usuarios.service.RecuperacionSimpleService;
import com.ucanscan.usuarios.service.UsuariosService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.test.context.junit.jupiter.web.SpringJUnitWebConfig;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;
import org.springframework.web.context.WebApplicationContext;
import org.springframework.web.servlet.config.annotation.EnableWebMvc;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.reset;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.setup.SecurityMockMvcConfigurers.springSecurity;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Pruebas de la capa web: reglas de acceso por rol (SecurityConfig) y validacion
 * de tokens (TokenFilter). Los servicios y el repositorio de sesiones son simulados,
 * por lo que no se necesita PostgreSQL.
 */
@SpringJUnitWebConfig(classes = SeguridadWebTest.Config.class)
class SeguridadWebTest {

    @Configuration
    @EnableWebMvc
    @EnableWebSecurity
    @Import({SecurityConfig.class, ErroresController.class})
    static class Config {
        @Bean UsuariosService usuariosService() { return mock(UsuariosService.class); }
        @Bean RecuperacionSimpleService recuperacionService() { return mock(RecuperacionSimpleService.class); }
        @Bean SesionRepository sesionRepository() { return mock(SesionRepository.class); }
        @Bean UsuariosController usuariosController(UsuariosService servicio) {
            return new UsuariosController(servicio);
        }
        @Bean RecuperacionSimpleController recuperacionController(RecuperacionSimpleService servicio) {
            return new RecuperacionSimpleController(servicio);
        }
    }

    private static final String TOKEN = "token-de-prueba-123";
    private static final String BASE = "/api/usuarios";

    @Autowired WebApplicationContext contexto;
    @Autowired UsuariosService usuariosService;
    @Autowired RecuperacionSimpleService recuperacionService;
    @Autowired SesionRepository sesiones;

    MockMvc mvc;

    @BeforeEach
    void preparar() {
        reset(usuariosService, recuperacionService, sesiones);
        mvc = org.springframework.test.web.servlet.setup.MockMvcBuilders
            .webAppContextSetup(contexto)
            .apply(springSecurity())
            .build();
    }

    // ---------- Utilidades ----------

    private UsuarioDto sesionValida(String token, Rol rol, Instant expira) {
        Usuario usuario = new Usuario();
        usuario.setId(UUID.randomUUID());
        usuario.setNombre("Usuario " + rol);
        usuario.setCorreo(rol.name().toLowerCase() + "@ucanscan.local");
        usuario.setRol(rol);
        Sesion sesion = new Sesion();
        sesion.setUsuario(usuario);
        sesion.setTokenHash(TokenUtil.hash(token));
        sesion.setExpiraEn(expira);
        when(sesiones.findByTokenHashAndRevocadaFalse(TokenUtil.hash(token)))
            .thenReturn(Optional.of(sesion));
        return UsuarioDto.de(usuario);
    }

    private UsuarioDto sesionValida(Rol rol) {
        return sesionValida(TOKEN, rol, Instant.now().plusSeconds(3600));
    }

    private static MockHttpServletRequestBuilder conToken(MockHttpServletRequestBuilder peticion) {
        return peticion.header("Authorization", "Bearer " + TOKEN);
    }

    private static MockHttpServletRequestBuilder json(MockHttpServletRequestBuilder peticion, String cuerpo) {
        return peticion.contentType(MediaType.APPLICATION_JSON).content(cuerpo);
    }

    // ---------- Rutas publicas ----------

    @Test
    void saludEsPublica() throws Exception {
        mvc.perform(get(BASE + "/salud"))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.servicio").value("usuarios"))
            .andExpect(jsonPath("$.estado").value("OK"));
    }

    @Test
    void loginEsPublicoYDevuelveToken() throws Exception {
        UsuarioDto dto = new UsuarioDto(UUID.randomUUID(), "Demo", "demo@ucanscan.local", Rol.OPERADOR);
        when(usuariosService.iniciarSesion(any()))
            .thenReturn(new LoginResponse("TOKEN-FICTICIO", "Bearer", Instant.parse("2030-01-01T00:00:00Z"), dto));

        mvc.perform(json(post(BASE + "/login"),
                """
                {"correo":"demo@ucanscan.local","contrasena":"ClaveDemo2026!"}
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.token").value("TOKEN-FICTICIO"))
            .andExpect(jsonPath("$.usuario.rol").value("OPERADOR"));
    }

    @Test
    void restablecerConCodigoEsPublico() throws Exception {
        mvc.perform(json(post(BASE + "/recuperacion/restablecer"),
                """
                {"correo":"demo@ucanscan.local","codigo":"CODIGO-FICTICIO","nuevaContrasena":"OtraClave2026!"}
                """))
            .andExpect(status().isNoContent());
    }

    // ---------- Validacion de datos ----------

    @Test
    void loginConCorreoInvalidoDevuelve400SinLlamarAlServicio() throws Exception {
        mvc.perform(json(post(BASE + "/login"),
                """
                {"correo":"no-es-correo","contrasena":"x"}
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Revise los datos enviados"));
        verifyNoInteractions(usuariosService);
    }

    @Test
    void crearCuentaConContrasenaCortaDevuelve400() throws Exception {
        sesionValida(Rol.ADMINISTRADOR);
        mvc.perform(json(conToken(post(BASE + "/admin/crear")),
                """
                {"nombre":"Ana","correo":"ana@ucanscan.local","contrasena":"corta","rol":"OPERADOR"}
                """))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("Revise los datos enviados"));
        verifyNoInteractions(usuariosService);
    }

    // ---------- Token: ausente, invalido, vencido, revocado ----------

    @Test
    void perfilSinTokenDevuelve401() throws Exception {
        mvc.perform(get(BASE + "/perfil"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.error").value("Se requiere iniciar sesion"));
    }

    @Test
    void tokenDesconocidoDevuelve401() throws Exception {
        // El repositorio simulado no conoce ninguna sesion (Optional.empty por defecto).
        mvc.perform(get(BASE + "/perfil").header("Authorization", "Bearer inventado"))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenRevocadoDevuelve401() throws Exception {
        // findByTokenHashAndRevocadaFalse no devuelve sesiones revocadas.
        when(sesiones.findByTokenHashAndRevocadaFalse(TokenUtil.hash(TOKEN))).thenReturn(Optional.empty());
        mvc.perform(conToken(get(BASE + "/perfil")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenVencidoDevuelve401() throws Exception {
        sesionValida(TOKEN, Rol.ADMINISTRADOR, Instant.now().minusSeconds(60));
        mvc.perform(conToken(get(BASE + "/perfil")))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void encabezadoSinPrefijoBearerDevuelve401() throws Exception {
        sesionValida(Rol.OPERADOR);
        mvc.perform(get(BASE + "/perfil").header("Authorization", TOKEN))
            .andExpect(status().isUnauthorized());
    }

    @Test
    void tokenExcesivamenteLargoSeRechazaSinConsultarSesiones() throws Exception {
        String largo = "a".repeat(201);
        mvc.perform(get(BASE + "/perfil").header("Authorization", "Bearer " + largo))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(sesiones);
    }

    @Test
    void sinTokenNoSeConsultanSesiones() throws Exception {
        mvc.perform(get(BASE + "/perfil")).andExpect(status().isUnauthorized());
        verifyNoInteractions(sesiones);
    }

    // ---------- Usuario autenticado ----------

    @ParameterizedTest
    @EnumSource(Rol.class)
    void cualquierRolConTokenValidoVeSuPerfil(Rol rol) throws Exception {
        UsuarioDto dto = sesionValida(rol);
        when(usuariosService.perfil(dto.id())).thenReturn(dto);

        mvc.perform(conToken(get(BASE + "/perfil")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rol").value(rol.name()))
            .andExpect(jsonPath("$.correo").value(dto.correo()));
    }

    @Test
    void perfilNuncaExponeContrasenaNiHash() throws Exception {
        UsuarioDto dto = sesionValida(Rol.OPERADOR);
        when(usuariosService.perfil(dto.id())).thenReturn(dto);

        mvc.perform(conToken(get(BASE + "/perfil")))
            .andExpect(jsonPath("$.contrasena").doesNotExist())
            .andExpect(jsonPath("$.claveHash").doesNotExist());
    }

    // ---------- Solo ADMINISTRADOR ----------

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = {"OPERADOR", "ENCARGADO_BODEGA", "GERENTE"})
    void rolesNoAdministradoresNoPuedenListarUsuarios(Rol rol) throws Exception {
        sesionValida(rol);
        mvc.perform(conToken(get(BASE + "/admin/lista")))
            .andExpect(status().isForbidden())
            .andExpect(jsonPath("$.error").value("No tiene permisos para esta operacion"));
        verifyNoInteractions(usuariosService);
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = {"OPERADOR", "ENCARGADO_BODEGA", "GERENTE"})
    void rolesNoAdministradoresNoPuedenCrearCuentas(Rol rol) throws Exception {
        sesionValida(rol);
        mvc.perform(json(conToken(post(BASE + "/admin/crear")),
                """
                {"nombre":"Ana","correo":"ana@ucanscan.local","contrasena":"ClaveSegura2026!","rol":"ADMINISTRADOR"}
                """))
            .andExpect(status().isForbidden());
        verifyNoInteractions(usuariosService);
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = {"OPERADOR", "ENCARGADO_BODEGA", "GERENTE"})
    void rolesNoAdministradoresNoPuedenCambiarRoles(Rol rol) throws Exception {
        sesionValida(rol);
        mvc.perform(json(conToken(put(BASE + "/admin/" + UUID.randomUUID() + "/rol")),
                """
                {"rol":"ADMINISTRADOR"}
                """))
            .andExpect(status().isForbidden());
        verifyNoInteractions(usuariosService);
    }

    @ParameterizedTest
    @EnumSource(value = Rol.class, names = {"OPERADOR", "ENCARGADO_BODEGA", "GERENTE"})
    void rolesNoAdministradoresNoPuedenRegistrarCuentas(Rol rol) throws Exception {
        sesionValida(rol);
        mvc.perform(json(conToken(post(BASE + "/registro")),
                """
                {"nombre":"Ana","correo":"ana@ucanscan.local","contrasena":"ClaveSegura2026!"}
                """))
            .andExpect(status().isForbidden());
        verifyNoInteractions(usuariosService);
    }

    @Test
    void registroSinTokenDevuelve401() throws Exception {
        mvc.perform(json(post(BASE + "/registro"),
                """
                {"nombre":"Ana","correo":"ana@ucanscan.local","contrasena":"ClaveSegura2026!"}
                """))
            .andExpect(status().isUnauthorized());
        verifyNoInteractions(usuariosService);
    }

    @Test
    void listaAdminSinTokenDevuelve401() throws Exception {
        mvc.perform(get(BASE + "/admin/lista")).andExpect(status().isUnauthorized());
    }

    @Test
    void administradorPuedeListarUsuarios() throws Exception {
        sesionValida(Rol.ADMINISTRADOR);
        when(usuariosService.listarUsuarios()).thenReturn(List.of(
            new UsuarioDto(UUID.randomUUID(), "Maria", "maria@ucanscan.local", Rol.ENCARGADO_BODEGA)));

        mvc.perform(conToken(get(BASE + "/admin/lista")))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$[0].rol").value("ENCARGADO_BODEGA"));
    }

    @Test
    void administradorPuedeCrearCuentaConRol() throws Exception {
        sesionValida(Rol.ADMINISTRADOR);
        when(usuariosService.crearPorAdministrador(any())).thenReturn(
            new UsuarioDto(UUID.randomUUID(), "Ana", "ana@ucanscan.local", Rol.GERENTE));

        mvc.perform(json(conToken(post(BASE + "/admin/crear")),
                """
                {"nombre":"Ana","correo":"ana@ucanscan.local","contrasena":"ClaveSegura2026!","rol":"GERENTE"}
                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rol").value("GERENTE"));
    }

    @Test
    void administradorPuedeRegistrarOperador() throws Exception {
        sesionValida(Rol.ADMINISTRADOR);
        when(usuariosService.registrar(any())).thenReturn(
            new UsuarioDto(UUID.randomUUID(), "Ana", "ana@ucanscan.local", Rol.OPERADOR));

        mvc.perform(json(conToken(post(BASE + "/registro")),
                """
                {"nombre":"Ana","correo":"ana@ucanscan.local","contrasena":"ClaveSegura2026!"}
                """))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.rol").value("OPERADOR"));
    }

    @Test
    void administradorPuedeCambiarRol() throws Exception {
        sesionValida(Rol.ADMINISTRADOR);
        UUID objetivo = UUID.randomUUID();
        when(usuariosService.cambiarRol(objetivo, Rol.GERENTE)).thenReturn(
            new UsuarioDto(objetivo, "Ana", "ana@ucanscan.local", Rol.GERENTE));

        mvc.perform(json(conToken(put(BASE + "/admin/" + objetivo + "/rol")),
                """
                {"rol":"GERENTE"}
                """))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.rol").value("GERENTE"));
    }
}