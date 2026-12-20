package it.noleggio.configurations;

import it.noleggio.support.authentication.ErroriSicurezza;
import it.noleggio.support.authentication.JwtAuthenticationConverter;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.security.config.Customizer;
import org.springframework.security.config.annotation.method.configuration.EnableMethodSecurity;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.web.SecurityFilterChain;

// Configurazione di Spring Security (Spring.md "Spring Security"; slide Es5; FakeStore SecurityConfiguration).
// Il server è un OAuth2 RESOURCE SERVER: non gestisce password né login (li fa Keycloak, authorization server).
// Ogni richiesta porta il token JWT nell'header "Authorization: Bearer ..."; il filtro del resource server
// ne verifica la firma con le chiavi pubbliche di Keycloak (jwk-set-uri in application.yaml), la scadenza e
// l'emittente (issuer-uri), poi JwtAuthenticationConverter ne legge i ruoli.
// - Qui si decide solo CHI deve essere autenticato; i RUOLI si controllano nei controller con @PreAuthorize
//   (per questo serve @EnableMethodSecurity).
@Configuration
@EnableWebSecurity
@EnableMethodSecurity
public class SecurityConfiguration {

    @Autowired
    private JwtAuthenticationConverter jwtAuthenticationConverter;

    @Bean
    public SecurityFilterChain filterChain(HttpSecurity http) throws Exception {
        // errori 401 e 403 personalizzati
        ErroriSicurezza errori = new ErroriSicurezza();

        http
                // CSRF disattivato: l'attacco CSRF sfrutta il cookie di sessione che il browser manda da solo;
                // noi non abbiamo né sessione né cookie di autenticazione, il token lo allega il client a mano
                .csrf(csrf -> csrf.disable())
                // CORS con il CorsConfigurationSource di CorsConfiguration, applicato prima dei controlli di accesso
                .cors(Customizer.withDefaults())
                // server STATELESS (Esercitazioni.md): nessuna HttpSession, ogni richiesta porta il suo token
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .authorizeHttpRequests(auth -> auth
                        // preflight del browser: non porta il token
                        .requestMatchers(HttpMethod.OPTIONS, "/**").permitAll()
                        // letture pubbliche: mappa, negozi, orari e listino si vedono anche senza login
                        // ("/api/negozi/**" comprende anche "/api/negozi")
                        .requestMatchers(HttpMethod.GET, "/api/negozi/**", "/api/tipi-mezzo").permitAll()
                        // pagina d'errore di Spring: senza, un 404 o un 500 diventerebbe un 401
                        .requestMatchers("/error").permitAll()
                        // tutto il resto richiede un token valido.
                        // Differenza dal FakeStore: lì /users/**, /products/**, /purchases/** sono permitAll, cioè tutto aperto
                        .anyRequest().authenticated())
                // resource server: token JWT, convertiti con il nostro converter per leggere i ruoli del client - richiama ErroriSicurezza
                .oauth2ResourceServer(oauth2 -> oauth2
                        .jwt(jwt -> jwt.jwtAuthenticationConverter(jwtAuthenticationConverter))
                        .authenticationEntryPoint(errori)
                        .accessDeniedHandler(errori));
        return http.build();
    }
}
