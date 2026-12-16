package cl.duoc.acuachile.security;

import io.jsonwebtoken.Claims;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Component;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.List;

@Component
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtService jwtService;

    public JwtAuthenticationFilter(JwtService jwtService) {
        this.jwtService = jwtService;
    }

    @Override
    protected void doFilterInternal(
            HttpServletRequest request,
            HttpServletResponse response,
            FilterChain filterChain
    ) throws ServletException, IOException {
        String authHeader = request.getHeader("Authorization");

        if (authHeader != null && authHeader.startsWith("Bearer ")
                && SecurityContextHolder.getContext().getAuthentication() == null) {
            String token = authHeader.substring(7).trim();

            try {
                if (!token.isEmpty() && jwtService.isTokenValid(token)) {
                    Claims claims = jwtService.extractAllClaims(token);
                    String email = claims.getSubject();
                    String rol = claims.get("rol", String.class);

                    if (email != null && rol != null && !rol.isBlank()) {
                        String rolLimpio = rol.trim();
                        String authorityName = rolLimpio.startsWith("ROLE_")
                                ? rolLimpio
                                : "ROLE_" + rolLimpio;
                        
                        UsernamePasswordAuthenticationToken auth =
                                new UsernamePasswordAuthenticationToken(
                                        email,
                                        null,
                                        List.of(new SimpleGrantedAuthority(authorityName))
                                );
                        SecurityContextHolder.getContext().setAuthentication(auth);
                    }
                    System.out.println("JWT -> email=" + email + " | rol=" + rol + " | valid=" + jwtService.isTokenValid(token));
                }
                
            } catch (Exception ignored) {
                SecurityContextHolder.clearContext();
            }
        }

        filterChain.doFilter(request, response);
    }
}