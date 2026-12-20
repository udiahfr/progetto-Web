package it.noleggio.support.authentication;

import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.oauth2.jwt.Jwt;

// Dati dell'utente autenticato, letti dal token JWT di Keycloak.
// L'email è il legame tra l'account Keycloak e la riga della tabella utente (UNIQUE):
// i controller la leggono da qui, mai dal body o dai parametri della richiesta.
public class Utils {

    private Utils() {
    }

    // Il token validato da Spring Security (resource server)
    public static Jwt getToken() {
        return (Jwt) SecurityContextHolder.getContext().getAuthentication().getPrincipal();
    }

    // Claim "email" del token
    public static String getEmail() {
        return getToken().getClaimAsString("email");
    }
}
