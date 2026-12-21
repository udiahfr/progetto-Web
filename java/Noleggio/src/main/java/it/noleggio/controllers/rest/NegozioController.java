package it.noleggio.controllers.rest;

import it.noleggio.entities.Negozio;
import it.noleggio.entities.Orario;
import it.noleggio.entities.TipoMezzo;
import it.noleggio.services.NegozioService;
import it.noleggio.support.exceptions.IntervalloNonValidoException;
import it.noleggio.support.exceptions.NegozioNonTrovatoException;
import it.noleggio.support.exceptions.TipoMezzoNonTrovatoException;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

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
        return ResponseEntity.ok(negozioService.tuttiINegozi());
    }

    // GET /api/negozi/{id} → negozioService.getNegozio(id); NegozioNonTrovatoException → 404
    @GetMapping("/negozi/{id}")
    public ResponseEntity<Negozio> negozio(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(negozioService.getNegozio(id));
        } catch (NegozioNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }

    // GET /api/negozi/{id}/orari → negozioService.orariNegozio(id); NegozioNonTrovatoException → 404
    @GetMapping("/negozi/{id}/orari")
    public ResponseEntity<List<Orario>> orari(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(negozioService.orariNegozio(id));
        } catch (NegozioNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }

    // Metodo di supporto a disponibili() - legge la richiesta, ne controlla l'integrità e restituisce una mappa se è tutto corretto
    private Map<Long, Integer> leggiRichiesta(String richiesta) {
        Map<Long, Integer> mappa = new HashMap<>();
        for (String coppia : richiesta.split(",")) {
            String[] parti = coppia.trim().split(":");
            if (parti.length != 2)
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Formato non valido in '" + coppia + "': usa idTipo:quantità, per esempio 2:2,1:1");
            try {
                Long idTipo = Long.valueOf(parti[0].trim());
                int quantita = Integer.parseInt(parti[1].trim());
                if (quantita <= 0)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "La quantità del tipo " + idTipo + " deve essere maggiore di zero");
                if (mappa.put(idTipo, quantita) != null)
                    throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Il tipo " + idTipo + " compare più di una volta");
            } catch (NumberFormatException e) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Valori non numerici in '" + coppia + "'", e);
            }
        }
        return mappa;
    }

    // GET /api/negozi/disponibili?inizio=2026-12-20T10:00&fine=2026-12-20T13:00&richiesta=2:2,1:1
    // Ricerca sulla mappa SENZA distanza: negozi aperti e con abbastanza mezzi liberi; il frontend toglie gli altri.
    @GetMapping("/negozi/disponibili")
    public ResponseEntity<List<Negozio>> disponibili(@RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inizio,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fine,
                                                     @RequestParam String richiesta) {
        try {
            Map<Long, Integer> mappa = leggiRichiesta(richiesta);
            return ResponseEntity.ok(negozioService.cercaNegoziDisponibili(inizio, fine, mappa));
        } catch (IntervalloNonValidoException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (TipoMezzoNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }

    // GET /api/negozi/{id}/primo-orario?inizio=&fine=&richiesta= (F3, proposta alternativa nello stesso negozio)
    @GetMapping("/negozi/{id}/primo-orario")
    public ResponseEntity<LocalDateTime> primoOrario(@PathVariable Long id,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime inizio,
                                                     @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE_TIME) LocalDateTime fine,
                                                     @RequestParam String richiesta) {
        try {
            Map<Long, Integer> mappa = leggiRichiesta(richiesta);
            Optional<LocalDateTime> orario = negozioService.primoOrarioUtile(id, inizio, fine, mappa);
            if (orario.isEmpty())
                throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Nessun orario utile nel negozio " + id + " in questa giornata");
            return ResponseEntity.ok(orario.get());
        } catch (IntervalloNonValidoException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (NegozioNonTrovatoException | TipoMezzoNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }

    // GET /api/tipi-mezzo → negozioService.listino() (tipi di mezzo con i prezzi, F4)
    @GetMapping("/tipi-mezzo")
    public ResponseEntity<List<TipoMezzo>> listino() {
        return ResponseEntity.ok(negozioService.listino());
    }
}
