package com.emergency.gateway.config;

import com.emergency.gateway.security.JwtAuthenticationFilter;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.buffer.DataBuffer;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.server.reactive.ServerHttpResponse;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.SecurityWebFiltersOrder;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;
import reactor.core.publisher.Mono;

import java.nio.charset.StandardCharsets;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;

    public SecurityConfig(JwtAuthenticationFilter jwtAuthenticationFilter) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
    }

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http
                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .addFilterBefore(jwtAuthenticationFilter, SecurityWebFiltersOrder.AUTHENTICATION)
                .exceptionHandling(exceptions -> exceptions
                        .authenticationEntryPoint((exchange, ex) -> {
                            ServerHttpResponse response = exchange.getResponse();
                            response.setStatusCode(HttpStatus.UNAUTHORIZED);
                            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            String path = exchange.getRequest().getURI().getPath();
                            String json = String.format(
                                    "{\"timestamp\":\"%s\",\"status\":401,\"error\":\"Unauthorized\",\"message\":\"Authentication required\",\"path\":\"%s\"}",
                                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                                    path
                            );
                            DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
                            return response.writeWith(Mono.just(buffer));
                        })
                        .accessDeniedHandler((exchange, denied) -> {
                            ServerHttpResponse response = exchange.getResponse();
                            response.setStatusCode(HttpStatus.FORBIDDEN);
                            response.getHeaders().setContentType(MediaType.APPLICATION_JSON);
                            String path = exchange.getRequest().getURI().getPath();
                            String json = String.format(
                                    "{\"timestamp\":\"%s\",\"status\":403,\"error\":\"Forbidden\",\"message\":\"Access denied: insufficient permissions\",\"path\":\"%s\"}",
                                    LocalDateTime.now().format(DateTimeFormatter.ISO_LOCAL_DATE_TIME),
                                    path
                            );
                            DataBuffer buffer = response.bufferFactory().wrap(json.getBytes(StandardCharsets.UTF_8));
                            return response.writeWith(Mono.just(buffer));
                        })
                )
                .authorizeExchange(exchanges -> exchanges
                        // Allow CORS preflight requests
                        .pathMatchers(HttpMethod.OPTIONS).permitAll()

                        // Public Auth routes
                        .pathMatchers("/api/auth/**").permitAll()

                        // Incident routes
                        .pathMatchers(HttpMethod.GET, "/api/incidents/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers(HttpMethod.POST, "/api/incidents/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers("/api/incidents/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL")

                        // Resource routes
                        .pathMatchers(HttpMethod.GET, "/api/resources/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers(HttpMethod.PUT, "/api/resources/*/availability").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers("/api/resources/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL")

                        // Response routes
                        .pathMatchers(HttpMethod.GET, "/api/responses/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers(HttpMethod.PUT, "/api/responses/*/status").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers("/api/responses/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL")

                        // Audit routes
                        .pathMatchers(HttpMethod.POST, "/api/audits/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers(HttpMethod.GET, "/api/audits/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL")
                        .pathMatchers("/api/audits/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL")

                        // Notification routes
                        .pathMatchers(HttpMethod.GET, "/api/notifications/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL", "FIELD_RESPONDER")
                        .pathMatchers("/api/notifications/**").hasAnyRole("ADMIN", "EMERGENCY_OFFICIAL")

                        // Actuator endpoints
                        .pathMatchers("/actuator/**").permitAll()

                        // Any other route requires authentication
                        .anyExchange().authenticated()
                );

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration configuration = new CorsConfiguration();
        configuration.setAllowedOrigins(Arrays.asList("http://localhost:5173", "http://127.0.0.1:5173"));
        configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "OPTIONS", "PATCH"));
        configuration.setAllowedHeaders(Arrays.asList(
                "Authorization",
                "Content-Type",
                "X-Correlation-ID",
                "Accept",
                "Origin",
                "X-Requested-With"
        ));
        configuration.setExposedHeaders(Arrays.asList("Authorization", "X-Correlation-ID"));
        configuration.setAllowCredentials(true);
        configuration.setMaxAge(3600L);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
