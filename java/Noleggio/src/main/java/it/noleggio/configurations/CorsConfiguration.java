package it.noleggio.configurations;

import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.util.List;

// CORS (Esercitazioni.md, CORS): il browser blocca le risposte che arrivano da un'origine (schema + host + porta)
// diversa da quella della pagina, a meno che il server non le permetta con gli header Access-Control-*.
// Serve solo quando ci sarà un frontend su un'altra porta o dominio: Postman non controlla il CORS.
@Configuration
public class CorsConfiguration {

    // origine del frontend, da application.yaml (noleggio.frontend-url). Il frontend non è ancora deciso:
    // il default è quello di un server di sviluppo sulla porta 3000
    @Value("${noleggio.frontend-url}")
    private String frontendUrl;

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        org.springframework.web.cors.CorsConfiguration configuration = new org.springframework.web.cors.CorsConfiguration();
        configuration.setAllowedOrigins(List.of(frontendUrl));
        configuration.setAllowCredentials(true);
        // OPTIONS è il preflight: il browser lo manda prima delle richieste "non semplici" (JSON, header Authorization)
        configuration.setAllowedMethods(List.of("OPTIONS", "GET", "POST", "PUT", "PATCH", "DELETE"));
        // Authorization porta il token JWT, Content-Type il JSON del body
        configuration.setAllowedHeaders(List.of("Authorization", "Content-Type"));

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", configuration);
        return source;
    }
}
