package com.miniwallet.config;

import java.util.List;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {
	
	@Bean
	public SecurityFilterChain securityFilterChain(
	        HttpSecurity http,
	        JwtAuthenticationConverter jwtAuthenticationConverter
	) throws Exception {

	    return http
	            .cors(cors -> cors.configurationSource(corsConfigurationSource()))
	            .csrf(AbstractHttpConfigurer::disable)
	            .sessionManagement(sm ->
	                    sm.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
	            .authorizeHttpRequests(auth -> auth
	                    .requestMatchers("/api/auth/**").permitAll()
	                    .requestMatchers(
	                            "/swagger-ui/**",
	                            "/v3/api-docs/**",
	                            "/error"
	                    ).permitAll()

	                    .requestMatchers("/api/wallet/**")
	                    .hasAnyRole("USER", "BUSINESS")

	                    .requestMatchers("/api/business/**")
	                    .hasRole("BUSINESS")

	                    .requestMatchers("/api/admin/security/**")
	                    .hasRole("SEC_ADMIN")

	                    .requestMatchers("/api/reports/threats/export")
	                    .hasRole("SEC_ADMIN")

	                    .requestMatchers(
	                            "/api/reports/transactions/export",
	                            "/api/reports/profit-by-user/export"
	                    ).hasRole("BUSINESS")

	                    .anyRequest().authenticated()
	            )
	            .oauth2ResourceServer(oauth2 -> oauth2
	                    .jwt(jwt -> jwt
	                            .jwtAuthenticationConverter(jwtAuthenticationConverter)
	                    )
	            )
	            .build();
	}


@Bean
public CorsConfigurationSource corsConfigurationSource() {
    CorsConfiguration config = new CorsConfiguration();

    config.setAllowedOrigins(List.of(
        "http://localhost:5173",
        "http://localhost:5174",
        "http://localhost:5175",
        "http://localhost:5176",
        "http://localhost:5177"
    ));

    config.setAllowedMethods(List.of(
        "GET", "POST", "PUT", "PATCH",
        "DELETE", "OPTIONS"
    ));

    config.setAllowedHeaders(List.of("*"));
    config.setAllowCredentials(true);

    UrlBasedCorsConfigurationSource source =
        new UrlBasedCorsConfigurationSource();

    source.registerCorsConfiguration("/**", config);

    return source;
}

}
