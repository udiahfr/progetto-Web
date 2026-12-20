package it.noleggio.controllers.rest;

import it.noleggio.entities.Prenotazione;
import it.noleggio.entities.StatoPrenotazione;
import it.noleggio.services.AccountService;
import it.noleggio.services.NoleggioService;
import it.noleggio.services.PrenotazioneService;
import it.noleggio.support.richieste.RichiestaPrenotazione;
import it.noleggio.support.richieste.RichiestaRitiro;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;

// Back office del gestore (B1, B2, B4, B5; Analisi §5, §8.2, §11.4).
// Gli URL NON contengono l'id del negozio: il negozio è quello del gestore autenticato, ricavato con
// accountService.getGestore(Utils.getEmail()) PRIMA di chiamare il service (lettura separata, come in PrenotazioneController).
// Errori comuni a tutti i metodi:
//   UtenteNonTrovatoException → 404 · AccessoNegozioNegatoException → 403 FORBIDDEN (prenotazione di un altro negozio)
//   PrenotazioneNonTrovataException → 404 · StatoPrenotazioneNonValidoException → 409
//   OptimisticLockingFailureException (@Version, un altro gestore ha modificato la prenotazione) → 409 con messaggio chiaro
@RestController
@RequestMapping("/api/gestore")
@PreAuthorize("hasAuthority('gestore')")
public class GestoreController {
    @Autowired
    private AccountService accountService;
    @Autowired
    private PrenotazioneService prenotazioneService;
    @Autowired
    private NoleggioService noleggioService;

    // B1 — GET /api/gestore/prenotazioni?stato=PRENOTATA&data=2026-12-20&cerca=rossi&pageNumber=0&pageSize=10
    // TODO:
    // - prenotazioneService.prenotazioniNegozio(gestore, stato, data, cerca, pageNumber, pageSize);
    // - stato, data e cerca facoltativi (null = nessun filtro); ParametriRicercaNonValidiException → 400;
    // - lista vuota = 200.
    @GetMapping("/prenotazioni")
    public ResponseEntity<List<Prenotazione>> prenotazioni(@RequestParam(required = false) StatoPrenotazione stato,
                                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                                           @RequestParam(required = false) String cerca,
                                                           @RequestParam(defaultValue = "0") int pageNumber,
                                                           @RequestParam(defaultValue = "10") int pageSize) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: GestoreController.prenotazioni");
    }

    // B5 — POST /api/gestore/prenotazioni (prenotazione al banco, parte TF come quella online)
    // TODO:
    // - se richiesta.negozioId() non coincide con gestore.getNegozio().getId() → 403 (deciso 29/11);
    // - DA DECIDERE come il gestore indica il CLIENTE: creaPrenotazione vuole un Cliente registrato
    //   (es. email del cliente come parametro o in una richiesta apposita, letta prima con accountService);
    // - prenotazioneService.creaPrenotazione(cliente, gestore.getNegozio().getId(), richiesta) → 201 CREATED;
    // - stessi errori di PrenotazioneController.crea (404, 400, 409, 503 per il lock non ottenuto).
    @PostMapping("/prenotazioni")
    public ResponseEntity<Prenotazione> prenotaAlBanco(@RequestBody @Valid RichiestaPrenotazione richiesta) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: GestoreController.prenotaAlBanco");
    }

    // B2 — POST /api/gestore/prenotazioni/{id}/ritiro (parte TB: @Version sulla prenotazione)
    // body: { "codiceDocumento": "CA12345AB", "nome": "Mario", "cognome": "Rossi", "metodo": "CARTA" }
    // TODO:
    // - noleggioService.registraRitiro(gestore, id, richiesta) restituisce Optional<Pagamento>;
    // - DA DECIDERE la risposta: 200 con il pagamento, e se l'Optional è vuoto (totale 0, niente pagamento)
    //   200 con la prenotazione oppure 204 NO_CONTENT (il commento in NoleggioService dice "risponde con la prenotazione");
    // - OptimisticLockingFailureException → 409 "il ritiro della prenotazione {id} è già stato registrato da un altro gestore".
    @PostMapping("/prenotazioni/{id}/ritiro")
    public ResponseEntity<?> ritiro(@PathVariable Long id, @RequestBody @Valid RichiestaRitiro richiesta) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: GestoreController.ritiro");
    }

    // B4 — POST /api/gestore/prenotazioni/{id}/riconsegna (@Version; penali rimandate, vedi CLAUDE.md)
    // TODO: noleggioService.registraRiconsegna(gestore, id) → 200 con la prenotazione CONCLUSA; errori comuni.
    @PostMapping("/prenotazioni/{id}/riconsegna")
    public ResponseEntity<Prenotazione> riconsegna(@PathVariable Long id) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: GestoreController.riconsegna");
    }

    // Fuori dal nucleo (Analisi §10 "Dopo"): annullamento da parte del negozio, calendario riconsegne,
    // quantità dei mezzi (MagazzinoService), proroga, trasferimento, accessori.
}
