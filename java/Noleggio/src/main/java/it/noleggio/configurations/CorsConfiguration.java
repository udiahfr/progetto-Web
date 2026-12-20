package it.noleggio.configurations;

// CORS (Esercitazioni.md, CORS): il browser blocca le risposte di un'origine diversa da quella della pagina,
// a meno che il server non le permetta con gli header Access-Control-*. Serve solo quando ci sarà un frontend
// su un'altra porta/dominio; Postman non controlla il CORS.
//
// ⚠ Inattiva finché @Configuration e @Bean restano commentate (vedi SecurityConfiguration).
//
// TODO (da scrivere):
// - @Configuration, bean CorsConfigurationSource corsConfigurationSource() (non CorsFilter come nel FakeStore:
//   con Spring Security il CORS va dato alla catena di sicurezza con .cors(), altrimenti 401/403 senza header CORS);
// - setAllowCredentials(true) + origine PRECISA con addAllowedOriginPattern (es. http://localhost:3000):
//   il FakeStore usa "*" insieme alle credenziali, combinazione che Spring rifiuta;
// - metodi: OPTIONS (preflight), GET, POST, PUT, PATCH, DELETE; header: "*";
// - registerCorsConfiguration("/**", configuration).
// - Il nome della classe coincide con org.springframework.web.cors.CorsConfiguration: dentro va usato il nome
//   completo, oppure rinominare questa classe (es. CorsConfig).
// - Origine del frontend: da decidere quando si sceglie il frontend.
public class CorsConfiguration {

    // TODO @Bean corsConfigurationSource()
}
