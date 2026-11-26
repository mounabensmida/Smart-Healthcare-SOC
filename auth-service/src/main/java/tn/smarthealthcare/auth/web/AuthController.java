package tn.smarthealthcare.auth.web;

import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.RSAKey;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jwt.JwtClaimsSet;
import org.springframework.security.oauth2.jwt.JwtEncoder;
import org.springframework.security.oauth2.jwt.JwtEncoderParameters;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;
import tn.smarthealthcare.auth.entities.Utilisateur;
import tn.smarthealthcare.auth.repositories.UtilisateurRepository;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Map;

/**
 * POST /api/auth/login : vérifie l'identifiant et le mot de passe, puis renvoie un jeton JWT signé.
 * GET  /api/auth/jwks  : clé publique permettant aux autres services de vérifier les jetons.
 */
@RestController
@RequestMapping("/api/auth")
public class AuthController {

    @Autowired
    private UtilisateurRepository utilisateurRepository;
    @Autowired
    private PasswordEncoder passwordEncoder;
    @Autowired
    private JwtEncoder jwtEncoder;
    @Autowired
    private RSAKey rsaKey;
    @Value("${auth.duree-jeton}")
    private long dureeJeton;

    public record LoginRequest(String identifiant, String motDePasse) {
    }

    public record LoginResponse(String token, String role) {
    }

    @PostMapping("/login")
    public LoginResponse login(@RequestBody LoginRequest request) {
        Utilisateur utilisateur = utilisateurRepository.findByIdentifiant(request.identifiant())
                .filter(u -> passwordEncoder.matches(request.motDePasse(), u.getMotDePasse()))
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.UNAUTHORIZED, "Identifiants invalides"));

        Instant maintenant = Instant.now();
        JwtClaimsSet claims = JwtClaimsSet.builder()
                .issuer("smart-healthcare-auth")
                .subject(utilisateur.getIdentifiant())
                .claim("roles", List.of(utilisateur.getRole()))
                .issuedAt(maintenant)
                .expiresAt(maintenant.plus(dureeJeton, ChronoUnit.MINUTES))
                .build();
        String token = jwtEncoder.encode(JwtEncoderParameters.from(claims)).getTokenValue();
        return new LoginResponse(token, utilisateur.getRole());
    }

    @GetMapping("/jwks")
    public Map<String, Object> jwks() {
        return new JWKSet(rsaKey.toPublicJWK()).toJSONObject();
    }
}
