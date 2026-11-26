package tn.smarthealthcare.gateway;

import org.springframework.cloud.gateway.filter.GatewayFilterChain;
import org.springframework.cloud.gateway.filter.GlobalFilter;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Component;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

import java.security.Principal;

/**
 * Ajoute l'en-tête « X-Utilisateur » (identifiant du compte connecté, lu dans le JWT) à chaque requête
 * transmise : le service SOAP l'utilise pour la traçabilité. Une valeur envoyée par le client est
 * toujours remplacée, pour qu'on ne puisse pas se faire passer pour un autre utilisateur.
 */
@Component
public class UtilisateurFilter implements GlobalFilter {

    @Override
    public Mono<Void> filter(ServerWebExchange exchange, GatewayFilterChain chain) {
        return exchange.getPrincipal()
                .map(Principal::getName)
                .defaultIfEmpty("anonyme")
                .flatMap(utilisateur -> {
                    ServerHttpRequest requete = exchange.getRequest().mutate()
                            .headers(h -> h.set("X-Utilisateur", utilisateur))
                            .build();
                    return chain.filter(exchange.mutate().request(requete).build());
                });
    }
}
