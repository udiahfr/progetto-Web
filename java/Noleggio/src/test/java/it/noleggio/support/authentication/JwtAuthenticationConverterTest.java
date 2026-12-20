package it.noleggio.support.authentication;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.test.util.ReflectionTestUtils;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.*;

// Test unitario del converter: niente Spring, niente DB, niente Keycloak.
// Il token si costruisce a mano con i claim che metterebbe Keycloak.
class JwtAuthenticationConverterTest {

    private JwtAuthenticationConverter converter;

    @BeforeEach
    void setUp() {
        converter = new JwtAuthenticationConverter();
        // al posto di @Value("${keycloak.resource}"), che senza Spring non viene letto
        ReflectionTestUtils.setField(converter, "client", "noleggio-app");
    }

    private Jwt token(Map<String, Object> claims) {
        Jwt.Builder builder = Jwt.withTokenValue("token-di-prova")
                .header("alg", "RS256")
                .subject("utente-di-prova")
                .issuedAt(Instant.now())
                .expiresAt(Instant.now().plusSeconds(300));
        claims.forEach(builder::claim);
        return builder.build();
    }

    private Set<String> authority(AbstractAuthenticationToken autenticazione) {
        return autenticazione.getAuthorities().stream().map(GrantedAuthority::getAuthority).collect(Collectors.toSet());
    }

    @Test
    void ruoliDelClientDiventanoAuthoritySenzaPrefisso() {
        Jwt jwt = token(Map.of(
                "scope", "email profile",
                "resource_access", Map.of(
                        "noleggio-app", Map.of("roles", List.of("gestore")),
                        "account", Map.of("roles", List.of("manage-account")))));
        Set<String> authority = authority(converter.convert(jwt));
        assertTrue(authority.contains("gestore"));
        assertTrue(authority.contains("SCOPE_email"));            // quelle standard restano
        assertFalse(authority.contains("manage-account"));        // i ruoli di altri client no
        assertFalse(authority.contains("ROLE_gestore"));
    }

    @Test
    void tokenSenzaResourceAccessNonLanciaEccezioni() {
        Set<String> authority = authority(converter.convert(token(Map.of("scope", "email"))));
        assertEquals(Set.of("SCOPE_email"), authority);
    }

    @Test
    void clientSenzaRuoliNonLanciaEccezioni() {
        Jwt jwt = token(Map.of("resource_access", Map.of("noleggio-app", Map.of())));
        assertTrue(authority(converter.convert(jwt)).isEmpty());
    }
}
