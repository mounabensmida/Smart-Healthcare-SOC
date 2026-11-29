package tn.smarthealthcare.gateway;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.web.reactive.EnableWebFluxSecurity;
import org.springframework.security.config.web.server.ServerHttpSecurity;
import org.springframework.security.web.server.SecurityWebFilterChain;

/**
 * Contrôle d'accès centralisé : la Gateway vérifie le jeton JWT avant de transmettre la requête.
 * Le service REST revérifie le jeton et contrôle aussi « c'est bien MON rendez-vous ».
 */
@Configuration
@EnableWebFluxSecurity
public class SecurityConfig {

    @Bean
    public SecurityWebFilterChain securityWebFilterChain(ServerHttpSecurity http) {
        http.csrf(csrf -> csrf.disable())
            .authorizeExchange(ex -> ex
                .pathMatchers("/api/auth/**", "/fallback/**").permitAll()
                // le WSDL est public (documentation du contrat), les appels SOAP sont réservés
                .pathMatchers(HttpMethod.GET, "/DossierPatientWS").permitAll()
                .pathMatchers("/DossierPatientWS/**", "/DossierPatientWS").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                // tableau de bord GraphQL
                .pathMatchers("/graphql").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                // orchestrateur (partie A) : suivi des prises en charge et URL d'urgence du portail
                .pathMatchers("/api/prises-en-charge/**", "/api/prises-en-charge").hasAnyRole("MEDECIN", "ADMINISTRATEUR")
                .pathMatchers("/api/urgences/**").hasRole("ADMINISTRATEUR")
                .anyExchange().authenticated())
            .oauth2ResourceServer(oauth -> oauth.jwt(Customizer.withDefaults()));
        return http.build();
    }
}
