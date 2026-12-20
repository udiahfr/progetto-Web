package it.noleggio.support.authentication;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.convert.converter.Converter;
import org.springframework.security.authentication.AbstractAuthenticationToken;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.security.oauth2.server.resource.authentication.JwtAuthenticationToken;
import org.springframework.security.oauth2.server.resource.authentication.JwtGrantedAuthoritiesConverter;
import org.springframework.stereotype.Component;

import java.util.Collection;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

// Converte il token JWT di Keycloak in un'autenticazione di Spring Security
// Serve perché Spring, da solo, legge le authority solo dal claim "scope" (SCOPE_email, SCOPE_profile...), mentre
// Keycloak mette i ruoli del client in resource_access.<client>.roles. Senza questo converter
// @PreAuthorize("hasAuthority('gestore')") non vedrebbe mai i nostri ruoli → sempre 403.

// È un @Component: SecurityConfiguration lo riceve con l'iniezione delle dipendenze e lo passa al resource server.
@Component
public class JwtAuthenticationConverter implements Converter<Jwt, AbstractAuthenticationToken> {

    // il converter standard di Spring (authority dal claim "scope")
    private final JwtGrantedAuthoritiesConverter scopeConverter = new JwtGrantedAuthoritiesConverter();

    // nome del client Keycloak da cui leggere i ruoli (application.yaml, keycloak.resource)
    @Value("${keycloak.resource}")
    private String client;

    @Override
    public AbstractAuthenticationToken convert(Jwt jwt) {
        Collection<GrantedAuthority> authorities = Stream.concat(
                scopeConverter.convert(jwt).stream(),
                ruoliDelClient(jwt).stream()
        ).collect(Collectors.toSet());
        return new JwtAuthenticationToken(jwt, authorities);
    }

    // resource_access → <client> → roles. Ogni ruolo diventa un'authority con lo STESSO nome (cliente, gestore, admin)
    // Se il claim o il client mancano si restituisce un insieme vuoto invece di lanciare NullPointerException
    @SuppressWarnings("unchecked")
    private Set<GrantedAuthority> ruoliDelClient(Jwt jwt) {
        Map<String, Object> resourceAccess = jwt.getClaim("resource_access");
        if (resourceAccess == null || !(resourceAccess.get(client) instanceof Map<?, ?> risorsa))
            return Set.of();
        if (!(risorsa.get("roles") instanceof Collection<?> ruoli))
            return Set.of();
        return ((Collection<String>) ruoli).stream()
                .map(SimpleGrantedAuthority::new)
                .collect(Collectors.toSet());
    }
}
