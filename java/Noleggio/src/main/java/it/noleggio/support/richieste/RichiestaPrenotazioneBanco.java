package it.noleggio.support.richieste;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

// Prenotazione al banco: il gestore prenota per un cliente già registrato, indicato con la sua email.
// Perché l'email sta nel body e non come parametro dell'URL (?emailCliente=...):
// - è un dato personale, e gli URL finiscono nei log del server e nella cronologia;
// - così tutti i dati della richiesta stanno nel body e @Valid li controlla insieme, come per le altre richieste.
// I campi della prenotazione non sono ricopiati: c'è RichiestaPrenotazione annidata (@Valid valida anche i suoi campi),
// che il controller passa così com'è a creaPrenotazione.
public record RichiestaPrenotazioneBanco(
        @NotBlank @Email String emailCliente,
        @NotNull @Valid RichiestaPrenotazione prenotazione
) {}
