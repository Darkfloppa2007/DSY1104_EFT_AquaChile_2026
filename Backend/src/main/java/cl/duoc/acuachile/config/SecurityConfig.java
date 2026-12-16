package cl.duoc.acuachile.config;

import cl.duoc.acuachile.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

@Configuration
@EnableWebSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http, JwtAuthenticationFilter jwtFilter) throws Exception {
        http
                .cors(Customizer.withDefaults())
                .csrf(csrf -> csrf.disable())
                .sessionManagement(sm -> sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        .requestMatchers(
                                "/swagger-ui/**",
                                "/swagger-ui.html",
                                "/v3/api-docs/**",
                                "/api/auth/**"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/ofertas/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/postulaciones/**").permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/ofertas/**", "/api/ofertas")
                                .hasRole("ANALISTA_RECLUTAMIENTO")
                        .requestMatchers(HttpMethod.PUT, "/api/ofertas/**")
                                .hasRole("ANALISTA_RECLUTAMIENTO")
                        .requestMatchers(HttpMethod.PATCH, "/api/ofertas/**")
                                .hasRole("ANALISTA_RECLUTAMIENTO")
                        .requestMatchers(HttpMethod.DELETE, "/api/ofertas/**")
                                .hasRole("ANALISTA_RECLUTAMIENTO")

                        .requestMatchers(HttpMethod.GET,
                                "/api/solicitudes/**",
                                "/api/postulaciones/**",
                                "/api/ia/**"
                        ).hasAnyRole("ANALISTA_RECLUTAMIENTO", "EVALUADOR", "JEFATURA")

                        // Escritura/Mutaciones en solicitudes, postulaciones e IA: Jefatura bloqueada (403)
                        .requestMatchers(HttpMethod.POST, "/api/solicitudes/**", "/api/ia/**")
                                .hasAnyRole("ANALISTA_RECLUTAMIENTO", "EVALUADOR")
                        .requestMatchers(HttpMethod.PUT, "/api/solicitudes/**", "/api/postulaciones/**")
                                .hasAnyRole("ANALISTA_RECLUTAMIENTO", "EVALUADOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/solicitudes/**", "/api/postulaciones/**")
                                .hasAnyRole("ANALISTA_RECLUTAMIENTO", "EVALUADOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/solicitudes/**", "/api/postulaciones/**")
                                .hasAnyRole("ANALISTA_RECLUTAMIENTO", "EVALUADOR")

                        .anyRequest().authenticated()
                )
                .addFilterBefore(jwtFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOriginPatterns(List.of("*"));
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("*"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }
}
