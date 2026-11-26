package tn.smarthealthcare.gateway;

import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

/**
 * Réponses de repli quand un service ne répond pas (circuit breaker de la Gateway).
 * Chaque service garde son format d'erreur : JSON pour REST, SOAP Fault (XML) pour SOAP.
 */
@RestController
@RequestMapping("/fallback")
public class FallbackController {

    @RequestMapping("/rest")
    public ResponseEntity<Map<String, Object>> restIndisponible() {
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of(
                "status", 503,
                "error", "Service Unavailable",
                "message", "Le service Portail Patient est momentanément indisponible"));
    }

    @RequestMapping("/soap")
    public ResponseEntity<String> soapIndisponible() {
        String fault = "<S:Envelope xmlns:S=\"http://schemas.xmlsoap.org/soap/envelope/\"><S:Body><S:Fault>"
                + "<faultcode>S:Server</faultcode>"
                + "<faultstring>Le service Dossier Patient est momentanément indisponible</faultstring>"
                + "</S:Fault></S:Body></S:Envelope>";
        return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).contentType(MediaType.TEXT_XML).body(fault);
    }
}
