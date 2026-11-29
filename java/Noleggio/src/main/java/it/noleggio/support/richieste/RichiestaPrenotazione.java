package it.noleggio.support.richieste;

import jakarta.validation.constraints.*;

import java.util.Map;
import java.time.LocalDateTime;

// Cosa può mandare il client per prenotare: niente id, stato, prezzi o cliente (li decide il server)
// negozioId: online è il negozio scelto dal cliente; al banco il controller controlla che sia
// quello del gestore (altrimenti 403) e passa al service il negozio del gestore
public record RichiestaPrenotazione(
        @NotNull Long negozioId,
        @NotNull LocalDateTime inizio,
        @NotNull LocalDateTime fine,
        // id del tipo di mezzo → quantità, es. { "2": 2, "1": 1 }
        @NotEmpty Map<@NotNull Long, @NotNull @Positive Integer> mezzi
) {}
