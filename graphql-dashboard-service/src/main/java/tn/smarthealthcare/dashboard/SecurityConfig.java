package tn.smarthealthcare.dashboard;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

/**
 * Le tableau de bord est réservé aux médecins et aux administrateurs (jeton JWT d'auth-service).
 * La page GraphiQL est publique ; le jeton se met dans son onglet « Headers ».
 */
@Configuration
@EnableMethodSecurity   // @PreAuthorize sur la mutation des constantes (réservée à l'orchestrateur)
public class SecurityConfig {

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http.csrf(csrf -> csrf.disable())
            .sessionManagement(s -> s.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
            .authorizeHttpRequests(auth -> auth
                .requestMatchers("/graphiql/**", "/error").permitAll()
                .requestMatchers("/graphql/**").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                .anyRequest().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
