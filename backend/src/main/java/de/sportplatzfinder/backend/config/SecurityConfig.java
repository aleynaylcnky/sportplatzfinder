package de.sportplatzfinder.backend.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Locale;
import java.util.Map;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationConverter;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.security.web.SecurityFilterChain;

import jakarta.servlet.DispatcherType;

@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        return http
                .csrf(AbstractHttpConfigurer::disable)
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // Ensure error dispatches preserve real 400/404 responses for guests
                        .dispatcherTypeMatchers(DispatcherType.ERROR).permitAll()
                        // Admin-only routes (must stay above public GET matchers)
                        .requestMatchers("/api/admin/**").hasRole("ADMIN")
                        // Private user routes
                        .requestMatchers(HttpMethod.GET, "/api/korrekturmeldungen").authenticated()
                        // Public read access for guests
                        .requestMatchers(HttpMethod.GET,
                                "/api/sportarten",
                                "/api/sportplaetze",
                                "/api/sportplaetze/**",
                                "/api/fotos/**").permitAll()
                        // All remaining API endpoints (e.g. POST/PUT/DELETE) require a valid JWT
                        .requestMatchers("/api/**").authenticated()
                        .anyRequest().authenticated()
                )
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter()))
                )
                .build();
    }

    private JwtAuthenticationConverter jwtAuthenticationConverter() {
        JwtAuthenticationConverter converter = new JwtAuthenticationConverter();
        converter.setJwtGrantedAuthoritiesConverter(this::extractAuthorities);
        return converter;
    }

    /**
     * Keeps default scope authorities and maps Keycloak realm roles (realm_access.roles)
     * to Spring Security ROLE_* authorities (e.g. "ADMIN" -> "ROLE_ADMIN").
     */
    private Collection<GrantedAuthority> extractAuthorities(Jwt jwt) {
        JwtGrantedAuthoritiesConverter defaultConverter = new JwtGrantedAuthoritiesConverter();
        Collection<GrantedAuthority> defaultAuthorities = defaultConverter.convert(jwt);
        List<GrantedAuthority> authorities = new ArrayList<>(
                defaultAuthorities != null ? defaultAuthorities : List.of()
        );

        Object realmAccessClaim = jwt.getClaim("realm_access");
        if (realmAccessClaim instanceof Map<?, ?> realmAccess) {
            Object rolesClaim = realmAccess.get("roles");
            if (rolesClaim instanceof Collection<?> roles) {
                for (Object roleObj : roles) {
                    if (roleObj instanceof String role && !role.isBlank()) {
                        String normalized = role.startsWith("ROLE_")
                                ? role
                                : "ROLE_" + role.toUpperCase(Locale.ROOT);
                        authorities.add(new SimpleGrantedAuthority(normalized));
                    }
                }
            }
        }

        return authorities;
    }

}
