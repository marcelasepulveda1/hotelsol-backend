package cl.hotelsol.backend.config;

import cl.hotelsol.backend.security.JwtAuthFilter;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.authentication.configuration.AuthenticationConfiguration;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.Arrays;
import java.util.List;

/**
 * Configuración de Spring Security:
 * - Sin sesiones en el servidor (STATELESS): cada petición trae su token JWT.
 * - Reglas de acceso por rol (ADMIN, VENDEDOR, CLIENTE).
 * - CORS para que el frontend React pueda llamar a la API.
 */
@Configuration
public class SecurityConfig {

    private static final String API = "/api/v1";

    private final JwtAuthFilter jwtAuthFilter;

    @Value("${app.cors.origins}")
    private String corsOrigins;

    public SecurityConfig(JwtAuthFilter jwtAuthFilter) {
        this.jwtAuthFilter = jwtAuthFilter;
    }

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(Customizer.withDefaults())
                .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(e -> e
                        .authenticationEntryPoint((req, res, ex) -> escribirError(res, 401,
                                "Debes iniciar sesión (token ausente, inválido o vencido)"))
                        .accessDeniedHandler((req, res, ex) -> escribirError(res, 403,
                                "No tienes permisos para realizar esta acción")))
                .authorizeHttpRequests(auth -> auth
                        // Preflight de CORS
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // Documentación Swagger
                        .requestMatchers("/swagger-ui.html", "/swagger-ui/**", "/v3/api-docs/**").permitAll()
                        // Login, registro y renovación de token: públicos
                        .requestMatchers(API + "/auth/login", API + "/auth/registro", API + "/auth/refresh").permitAll()
                        // Catálogo de la tienda: cualquiera puede verlo
                        .requestMatchers(HttpMethod.GET, API + "/habitaciones/**", API + "/categorias/**",
                                API + "/servicios/**").permitAll()
                        // Crear, editar y eliminar catálogo: solo ADMIN
                        .requestMatchers(API + "/habitaciones/**", API + "/categorias/**", API + "/servicios/**")
                        .hasRole("ADMIN")
                        // Reservas propias del cliente
                        .requestMatchers(HttpMethod.GET, API + "/reservas/mis-reservas").authenticated()
                        .requestMatchers(HttpMethod.POST, API + "/reservas").hasAnyRole("CLIENTE", "ADMIN")
                        // Cancelar una reserva con devolución: el cliente (las suyas) o el ADMIN
                        .requestMatchers(HttpMethod.PUT, API + "/reservas/*/cancelar").hasAnyRole("CLIENTE", "ADMIN")
                        // Lista y detalle de reservas (órdenes): ADMIN y VENDEDOR
                        .requestMatchers(HttpMethod.GET, API + "/reservas/**").hasAnyRole("ADMIN", "VENDEDOR")
                        // Cambiar estado o eliminar reservas: solo ADMIN
                        .requestMatchers(API + "/reservas/**").hasRole("ADMIN")
                        // Reporte de ventas: solo ADMIN
                        .requestMatchers(API + "/reportes/**").hasRole("ADMIN")
                        // Gestión de usuarios: solo ADMIN
                        .requestMatchers(API + "/usuarios/**").hasRole("ADMIN")
                        // Cualquier otra ruta requiere estar autenticado
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public AuthenticationManager authenticationManager(AuthenticationConfiguration config) throws Exception {
        return config.getAuthenticationManager();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        config.setAllowedOrigins(Arrays.stream(corsOrigins.split(",")).map(String::trim).toList());
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type"));
        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }

    private static void escribirError(jakarta.servlet.http.HttpServletResponse res, int status, String mensaje)
            throws java.io.IOException {
        res.setStatus(status);
        res.setContentType("application/json;charset=UTF-8");
        String error = status == 401 ? "Unauthorized" : "Forbidden";
        res.getWriter().write("{\"status\":" + status + ",\"error\":\"" + error
                + "\",\"mensaje\":\"" + mensaje + "\"}");
    }
}
