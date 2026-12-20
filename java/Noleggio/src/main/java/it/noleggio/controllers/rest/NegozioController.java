package it.noleggio.controllers.rest;

import it.noleggio.entities.Negozio;
import it.noleggio.entities.Orario;
import it.noleggio.entities.TipoMezzo;
import it.noleggio.services.NegozioService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.List;

// Letture pubbliche del front office (F2, F3, F4; Analisi §4.3, §4.4, §4.6, §8.2).
// Niente @PreAuthorize: in SecurityConfiguration le GET su /api/negozi/** e /api/tipi-mezzo sono permitAll,
// perché la mappa e i listini si vedono anche senza login. Tutte letture: nel service @Transactional(readOnly = true).
@RestController
@RequestMapping("/api")
public class NegozioController {
    @Autowired
    private NegozioService negozioService;

    // GET /api/negozi → negozioService.tuttiINegozi(). Lista non paginata: i negozi sono pochi e servono tutti per la mappa.
    @GetMapping("/negozi")
    public ResponseEntity<List<Negozio>> tutti() {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: NegozioController.tutti");
    }

    // GET /api/negozi/{id} → negozioService.getNegozio(id); NegozioNonTrovatoException → 404
    @GetMapping("/negozi/{id}")
    public ResponseEntity<Negozio> negozio(@PathVariable Long id) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: NegozioController.negozio");
    }

    // GET /api/negozi/{id}/orari → negozioService.orariNegozio(id); NegozioNonTrovatoException → 404
    @GetMapping("/negozi/{id}/orari")
    public ResponseEntity<List<Orario>> orari(@PathVariable Long id) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: NegozioController.orari");
    }

    // GET /api/negozi/disponibili?inizio=2026-12-20T10:00&fine=2026-12-20T13:00&richiesta=2:2,1:1
    // Ricerca sulla mappa SENZA distanza (deciso 29/11): negozi aperti e con abbastanza mezzi liberi; il frontend toglie gli altri.
    // TODO:
    // - convertire "richiesta" (idTipo:quantità separati da virgola) in Map<Long, Integer>: metodo privato di supporto;
    //   formato sbagliato, quantità <= 0 o id ripetuti → 400 BAD_REQUEST con messaggio che dice cosa non va;
    // - negozioService.cercaNegoziDisponibili(inizio, fine, mappa);
    // - IntervalloNonValidoException → 400, TipoMezzoNonTrovatoException → 404;
    // - lista vuota = 200 (nessun negozio disponibile non è un errore).
    @GetMapping("/negozi/disponibili")
    public ResponseEntity<List<Negozio>> disponibili(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inizio,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fine,
                                                     @RequestParam String richiesta) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: NegozioController.disponibili");
    }

    // GET /api/negozi/{id}/primo-orario?inizio=&fine=&richiesta= (F3, proposta alternativa nello stesso negozio)
    // TODO:
    // - stessa conversione di "richiesta" di disponibili();
    // - negozioService.primoOrarioUtile(id, inizio, fine, mappa) restituisce Optional<LocalDateTime>;
    // - DA DECIDERE la risposta quando l'Optional è vuoto: 200 con body vuoto/null oppure 404 "nessun orario utile";
    // - NegozioNonTrovatoException / TipoMezzoNonTrovatoException → 404, IntervalloNonValidoException → 400.
    @GetMapping("/negozi/{id}/primo-orario")
    public ResponseEntity<LocalDateTime> primoOrario(@PathVariable Long id,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inizio,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fine,
                                                     @RequestParam String richiesta) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: NegozioController.primoOrario");
    }

    // GET /api/tipi-mezzo → negozioService.listino() (tipi di mezzo con i prezzi, F4)
    @GetMapping("/tipi-mezzo")
    public ResponseEntity<List<TipoMezzo>> listino() {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: NegozioController.listino");
    }
}
