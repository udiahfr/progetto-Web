package it.noleggio.configurations;

import it.noleggio.controllers.rest.GestoreController;
import it.noleggio.controllers.rest.NegozioController;
import it.noleggio.controllers.rest.PrenotazioneController;
import it.noleggio.entities.Gestore;
import it.noleggio.services.AccountService;
import it.noleggio.services.NegozioService;
import it.noleggio.services.NoleggioService;
import it.noleggio.services.PrenotazioneService;
import it.noleggio.support.authentication.JwtAuthenticationConverter;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.jwt;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.options;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

// Test della catena di sicurezza (SecurityConfiguration + CorsConfiguration), senza Keycloak e senza DB:
// jwt() di spring-security-test mette nel contesto un token già "validato" con le authority che scegliamo noi,
// e i service sono sostituiti da mock. Il converter dei ruoli ha il suo test (JwtAuthenticationConverterTest).
@WebMvcTest(controllers = {GestoreController.class, NegozioController.class, PrenotazioneController.class})
@Import({SecurityConfiguration.class, CorsConfiguration.class, JwtAuthenticationConverter.class})
class SicurezzaTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AccountService accountService;
    @MockitoBean
    private PrenotazioneService prenotazioneService;
    @MockitoBean
    private NoleggioService noleggioService;
    @MockitoBean
    private NegozioService negozioService;

    @Test
    void letturePubblicheSenzaToken() throws Exception {
        // NegozioController è ancora da scrivere (501): conta che non risponda 401, cioè che la sicurezza lo lasci passare
        mockMvc.perform(get("/api/tipi-mezzo")).andExpect(status().isNotImplemented());
        mockMvc.perform(get("/api/negozi")).andExpect(status().isNotImplemented());
    }

    @Test
    void senzaTokenRisponde401() throws Exception {
        mockMvc.perform(get("/api/gestore/prenotazioni")).andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/prenotazioni/mie")).andExpect(status().isUnauthorized());
    }

    @Test
    void ruoloSbagliatoRisponde403() throws Exception {
        mockMvc.perform(get("/api/gestore/prenotazioni")
                        .with(jwt().authorities(new SimpleGrantedAuthority("cliente"))))
                .andExpect(status().isForbidden());
        mockMvc.perform(get("/api/prenotazioni/mie")
                        .with(jwt().authorities(new SimpleGrantedAuthority("gestore"))))
                .andExpect(status().isForbidden());
    }

    @Test
    void gestoreConTokenValidoPassa() throws Exception {
        when(accountService.getGestore("gestore.centro@noleggio.test")).thenReturn(new Gestore());
        when(prenotazioneService.prenotazioniNegozio(any(), any(), any(), any(), anyInt(), anyInt())).thenReturn(List.of());
        mockMvc.perform(get("/api/gestore/prenotazioni")
                        .with(jwt().jwt(token -> token.claim("email", "gestore.centro@noleggio.test"))
                                .authorities(new SimpleGrantedAuthority("gestore"))))
                .andExpect(status().isOk());
    }

    @Test
    void preflightDelFrontendAmmesso() throws Exception {
        mockMvc.perform(options("/api/gestore/prenotazioni")
                        .header("Origin", "http://localhost:3000")
                        .header("Access-Control-Request-Method", "GET")
                        .header("Access-Control-Request-Headers", "Authorization"))
                .andExpect(status().isOk())
                .andExpect(header().string("Access-Control-Allow-Origin", "http://localhost:3000"));
    }

    @Test
    void preflightDaAltraOrigineRifiutato() throws Exception {
        mockMvc.perform(options("/api/gestore/prenotazioni")
                        .header("Origin", "http://sito-malevolo.example")
                        .header("Access-Control-Request-Method", "GET"))
                .andExpect(status().isForbidden());
    }
}
