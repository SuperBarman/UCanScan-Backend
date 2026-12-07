package com.ucanscan.usuarios.security;

import com.ucanscan.usuarios.repository.SesionRepository;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;

@Configuration
public class SecurityConfig {
    @Bean
    PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder(10);
    }

    @Bean
    SecurityFilterChain filtros(HttpSecurity http, SesionRepository sesiones) throws Exception {
        return http
            .csrf(csrf -> csrf.disable()) // Solo API stateless con token Bearer
            .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .formLogin(login -> login.disable())
            .httpBasic(basic -> basic.disable())
            .authorizeHttpRequests(auth -> auth
                .requestMatchers(HttpMethod.GET, "/api/usuarios/salud").permitAll()
                .requestMatchers(HttpMethod.POST, "/api/usuarios/login",
                    "/api/usuarios/recuperacion/restablecer").permitAll()
                // El registro no es publico. Solo ADMINISTRADOR puede crear cuentas.
                .requestMatchers(HttpMethod.POST, "/api/usuarios/registro").hasRole("ADMINISTRADOR")
                .requestMatchers("/api/usuarios/admin/**").hasRole("ADMINISTRADOR")
                .anyRequest().authenticated())
            .exceptionHandling(errors -> errors
                .authenticationEntryPoint((request, response, ex) -> {
                    response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"error\":\"Se requiere iniciar sesion\"}");
                })
                .accessDeniedHandler((request, response, ex) -> {
                    response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                    response.setContentType("application/json;charset=UTF-8");
                    response.getWriter().write("{\"error\":\"No tiene permisos para esta operacion\"}");
                }))
            .addFilterBefore(new TokenFilter(sesiones), UsernamePasswordAuthenticationFilter.class)
            .build();
    }
}
