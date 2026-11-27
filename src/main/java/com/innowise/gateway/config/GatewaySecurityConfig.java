package com.innowise.gateway.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.reactive.CorsConfigurationSource;
import org.springframework.web.cors.reactive.UrlBasedCorsConfigurationSource;

import org.springframework.security.oauth2.jwt.NimbusReactiveJwtDecoder;
import org.springframework.security.oauth2.jwt.ReactiveJwtDecoder;
import java.time.Duration;
import org.springframework.security.oauth2.jwt.JwtTimestampValidator;
import org.springframework.beans.factory.annotation.Value;
import java.util.Arrays;
import java.util.List;

@Configuration
@EnableWebFluxSecurity
public class GatewaySecurityConfig {

        @Value("${spring.security.oauth2.resourceserver.jwt.issuer-uri}")
        private String issuerUri;

        /** Comma-separated list of frontend origins allowed to call the gateway. */
        @Value("${app.cors.allowed-origins:" + DEFAULT_ALLOWED_ORIGINS + "}")
        private String allowedOrigins = DEFAULT_ALLOWED_ORIGINS;

        static final String DEFAULT_ALLOWED_ORIGINS = "http://localhost:4200,http://localhost:5173";

        @Bean
        public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
                return http
                                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                                .csrf(ServerHttpSecurity.CsrfSpec::disable)
                                .authorizeExchange(exchanges -> exchanges
                                                .pathMatchers("/actuator/**").permitAll()
                                                .pathMatchers("/swagger-ui/**", "/v3/api-docs/**", "/swagger-ui.html",
                                                                "/webjars/**")
                                                .permitAll()
                                                .pathMatchers("/user-service/v3/api-docs/**",
                                                                "/order-service/v3/api-docs/**")
                                                .permitAll()
                                                .pathMatchers(org.springframework.http.HttpMethod.POST,
                                                                "/api/users/register")
                                                .permitAll()
                                                .anyExchange().authenticated())
                                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtDecoder(jwtDecoder())))
                                .build();
        }

        @Bean
        public ReactiveJwtDecoder jwtDecoder() {
                String jwkSetUri = issuerUri + "/protocol/openid-connect/certs";
                NimbusReactiveJwtDecoder jwtDecoder = NimbusReactiveJwtDecoder.withJwkSetUri(jwkSetUri).build();
                JwtTimestampValidator validator = new JwtTimestampValidator(Duration.ofSeconds(60));
                jwtDecoder.setJwtValidator(validator);

                return jwtDecoder;
        }

        @Bean
        public CorsConfigurationSource corsConfigurationSource() {
                CorsConfiguration configuration = new CorsConfiguration();
                configuration.setAllowedOrigins(Arrays.stream(allowedOrigins.split(","))
                                .map(String::trim)
                                .filter(origin -> !origin.isEmpty())
                                .toList());
                configuration.setAllowedMethods(Arrays.asList("GET", "POST", "PUT", "DELETE", "PATCH", "OPTIONS"));
                configuration.setAllowedHeaders(List.of("*"));
                configuration.setAllowCredentials(true);
                configuration.setExposedHeaders(Arrays.asList("Authorization", "X-User-Id"));
                configuration.setMaxAge(3600L);

                UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
                source.registerCorsConfiguration("/**", configuration);
                return source;
        }
}
