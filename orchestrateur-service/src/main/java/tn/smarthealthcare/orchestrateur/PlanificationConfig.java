package tn.smarthealthcare.orchestrateur;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.scheduling.annotation.EnableScheduling;

/**
 * Tâches planifiées : avancement des ambulances (15 s) et envoi des lots de constantes (5 s).
 * Désactivables (planification.active=false) pour que les tests les appellent eux-mêmes.
 */
@Configuration
@EnableScheduling
@ConditionalOnProperty(name = "planification.active", havingValue = "true", matchIfMissing = true)
public class PlanificationConfig {
}
