package tn.smarthealthcare.portail;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Sécurité stateless : chaque requête porte un jeton JWT (en-tête Authorization: Bearer ...).
 * Les droits par rôle sont définis ici ; le contrôle « c'est bien MON rendez-vous » est fait dans le service.
 */
@Configuration
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/swagger-ui/**", "/swagger-ui.html", "/v3/api-docs/**", "/error").permitAll()
                .requestMatchers("/api/patients/me/**").hasRole("PATIENT")
                .requestMatchers(HttpMethod.GET, "/api/patients").hasRole("ADMINISTRATEUR")
                .requestMatchers(HttpMethod.POST, "/api/rendez-vous").hasRole("PATIENT")
                .requestMatchers(HttpMethod.PATCH, "/api/rendez-vous/*/statut").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                .requestMatchers(HttpMethod.POST, "/api/medecins/**").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                .requestMatchers(HttpMethod.DELETE, "/api/medecins/**").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                .requestMatchers(HttpMethod.PATCH, "/api/creneaux/**").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                .requestMatchers(HttpMethod.POST, "/api/ordonnances").hasRole("MEDECIN")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
