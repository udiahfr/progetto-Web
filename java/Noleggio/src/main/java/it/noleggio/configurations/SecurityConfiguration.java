package it.noleggio.configurations;

// Configurazione di Spring Security (Spring.md "Spring Security"; slide Es5; FakeStore SecurityConfiguration).
// Il server è un OAuth2 RESOURCE SERVER: non gestisce password né login (li fa Keycloak, authorization server),
// riceve il token JWT nell'header "Authorization: Bearer ...", ne controlla la firma e ne legge i ruoli.
//
// ⚠ Finché le annotazioni qui sotto restano commentate la classe non fa nulla e vale la configurazione di
//   default di Spring Security (tutti gli endpoint protetti, login con password generata nel log).
//   Si attivano tutte insieme, dopo aver scritto JwtAuthenticationConverter e la sezione security di application.yaml.
//
// TODO (da scrivere):
// - annotazioni: @Configuration, @EnableWebSecurity, @EnableMethodSecurity (serve per @PreAuthorize nei controller);
// - bean Converter<Jwt, AbstractAuthenticationToken> jwtAuthenticationConverter() → new JwtAuthenticationConverter();
// - bean SecurityFilterChain filterChain(HttpSecurity http):
//     · csrf disattivato: niente sessione né cookie di autenticazione, il token lo allega il client a mano;
//     · cors(Customizer.withDefaults()): usa il CorsConfigurationSource di CorsConfiguration, così anche le
//       risposte 401/403 hanno gli header CORS;
//     · sessionCreationPolicy(STATELESS): server stateless (Esercitazioni.md), nessuna HttpSession;
//     · authorizeHttpRequests:
//         OPTIONS /**                                   → permitAll (preflight del browser)
//         GET /api/negozi/**, GET /api/tipi-mezzo       → permitAll (mappa e listino visibili senza login)
//         /error                                        → permitAll (altrimenti gli errori diventano 401)
//         tutto il resto                                → authenticated()
//       I ruoli NON si controllano qui ma nei controller con @PreAuthorize (cliente, gestore, admin).
//       Differenza dal FakeStore: lì /users/**, /products/**, /purchases/** sono permitAll, cioè tutto aperto.
//     · oauth2ResourceServer(oauth -> oauth.jwt(jwt -> jwt.jwtAuthenticationConverter(...))).
// - controllare i nomi delle classi con Spring Boot 4 / Spring Security 7 (AntPathRequestMatcher del FakeStore
//   è stato tolto: si usano le stringhe in requestMatchers).
public class SecurityConfiguration {

    // TODO @Bean jwtAuthenticationConverter()

    // TODO @Bean filterChain(HttpSecurity http)
}
