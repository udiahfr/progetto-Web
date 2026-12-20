package it.noleggio.support.authentication;

import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.oauth2.jwt.Jwt;

// Converte il token JWT di Keycloak in un'autenticazione di Spring Security (slide Es5, "converter per i token JWT").
// Serve perché Spring, di default, legge i ruoli dal claim "scope", mentre Keycloak mette i ruoli del client in
// resource_access.<client>.roles. Senza questo converter @PreAuthorize("hasAuthority('gestore')") non vedrebbe
// mai i nostri ruoli.
//
// TODO (da scrivere):
// - nome del client Keycloak letto da application.yaml con @Value("${keycloak.resource}") (es. noleggio-app);
// - leggere il claim "resource_access" → mappa del client → lista "roles" (cliente, gestore, admin);
// - se il claim o il client mancano NON lanciare NullPointerException (le slide lo fanno): lista vuota,
//   così un token senza ruoli arriva ai controller come utente autenticato ma senza permessi → 403;
// - trasformare ogni ruolo in una SimpleGrantedAuthority con lo stesso nome;
// - restituire new JwtAuthenticationToken(source, authorities).
// Lo registra come bean SecurityConfiguration (jwtAuthenticationConverter).
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    @Override
    public AbstractAuthenticationToken convert(Jwt source) {
        // TODO vedi sopra
        throw new UnsupportedOperationException("TODO: JwtAuthenticationConverter.convert");
    }
}
