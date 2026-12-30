package com.example.question_service.config;

import com.example.question_service.security.JwtRoleConverter;
import lombok.RequiredArgsConstructor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

@Configuration
@EnableWebSecurity
@RequiredArgsConstructor
public class SecurityConfig {

    private final JwtRoleConverter jwtRoleConverter;

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(requests -> requests
                        .requestMatchers(
                                "/actuator/health",
                                "/actuator/health/**",
                                "/v3/api-docs/**",
                                "/swagger-ui/**",
                                "/swagger-ui.html"
                        ).permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/v1/questions/matches").authenticated()
                        .requestMatchers(HttpMethod.GET,
                                "/api/v1/companies",
                                "/api/v1/companies/*",
                                "/api/v1/companies/*/stats",
                                "/api/v1/companies/*/stats/dynamics",
                                "/api/v1/companies/*/questions",
                                "/api/v1/questions/*",
                                "/api/v1/stats/**",
                                "/api/v1/search",
                                "/api/v1/text-corrections"
                        ).permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/v1/companies", "/api/v1/companies/*/aliases").hasRole("MODERATOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/v1/companies/*").hasRole("MODERATOR")
                        .requestMatchers(HttpMethod.POST, "/api/v1/moderation/questions/delete").hasRole("ADMIN")
                        .requestMatchers("/api/v1/moderation/**").hasRole("MODERATOR")
                        .requestMatchers("/api/v1/submissions", "/api/v1/submissions/**").authenticated()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2.jwt(jwt -> jwt.jwtAuthenticationConverter(jwtRoleConverter)));
        return http.build();
    }
}
