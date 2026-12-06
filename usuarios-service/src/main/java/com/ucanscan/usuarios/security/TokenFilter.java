package com.ucanscan.usuarios.security;

import com.ucanscan.usuarios.repository.SesionRepository;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.authentication.WebAuthenticationDetailsSource;
import org.springframework.web.filter.OncePerRequestFilter;
import java.io.IOException;
import java.time.Instant;
import java.util.List;

public class TokenFilter extends OncePerRequestFilter {
    private final SesionRepository sesiones;

    public TokenFilter(SesionRepository sesiones) {
        this.sesiones = sesiones;
    }

    @Override
    protected void doFilterInternal(HttpServletRequest request, HttpServletResponse response,
                                    FilterChain chain) throws ServletException, IOException {
        String header = request.getHeader("Authorization");
        if (header != null && header.startsWith("Bearer ")) {
            String token = header.substring(7).trim();
            if (!token.isEmpty() && token.length() <= 200) {
                sesiones.findByTokenHashAndRevocadaFalse(TokenUtil.hash(token))
                    .filter(s -> s.getExpiraEn().isAfter(Instant.now()))
                    .ifPresent(s -> {
                        var usuario = s.getUsuario();
                        var auth = new UsernamePasswordAuthenticationToken(
                            usuario.getId().toString(), null,
                            List.of(new SimpleGrantedAuthority("ROLE_" + usuario.getRol().name())));
                        auth.setDetails(new WebAuthenticationDetailsSource().buildDetails(request));
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    });
            }
        }
        chain.doFilter(request, response);
    }
}
