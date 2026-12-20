package it.noleggio.controllers.rest;

import it.noleggio.entities.Cliente;
import it.noleggio.entities.Gestore;
import it.noleggio.entities.Pagamento;
import it.noleggio.entities.Prenotazione;
import it.noleggio.entities.StatoPrenotazione;
import it.noleggio.services.AccountService;
import it.noleggio.services.NoleggioService;
import it.noleggio.services.PrenotazioneService;
import it.noleggio.support.authentication.Utils;
import it.noleggio.support.exceptions.*;
import it.noleggio.support.richieste.RichiestaPrenotazione;
import it.noleggio.support.richieste.RichiestaPrenotazioneBanco;
import it.noleggio.support.richieste.RichiestaRitiro;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

// Back office del gestore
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

    // — GET /api/gestore/prenotazioni?stato=PRENOTATA&data=2026-12-20&cerca=rossi&pageNumber=0&pageSize=10
    // stato, data e cerca sono facoltativi: senza data il service usa oggi, senza stato e cerca non filtra.
    // Lista vuota = 200 (nessuna prenotazione non è un errore).
    @GetMapping("/prenotazioni")
    public ResponseEntity<List<Prenotazione>> prenotazioni(@RequestParam(required = false) StatoPrenotazione stato,
                                                           @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate data,
                                                           @RequestParam(required = false) String cerca,
                                                           @RequestParam(defaultValue = "0") int pageNumber,
                                                           @RequestParam(defaultValue = "10") int pageSize) {
        try {
            Gestore gestore = accountService.getGestore(Utils.getEmail());
            return ResponseEntity.ok(prenotazioneService.prenotazioniNegozio(gestore, stato, data, cerca, pageNumber, pageSize));
        } catch (UtenteNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (ParametriRicercaNonValidiException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    // — POST /api/gestore/prenotazioni (prenotazione al banco: stesso creaPrenotazione della prenotazione online)
    // Gestore e cliente si leggono PRIMA di creaPrenotazione, ognuno nella sua transazione di sola lettura:
    // dentro creaPrenotazione la prima query deve essere il lock sul negozio.
    // La richiesta della prenotazioni viene passata nel body della richiesta HTTP
    @PostMapping("/prenotazioni")
    public ResponseEntity<Prenotazione> prenotaAlBanco(@RequestBody @Valid RichiestaPrenotazioneBanco richiesta) {
        RichiestaPrenotazione dati = richiesta.prenotazione();
        try {
            Gestore gestore = accountService.getGestore(Utils.getEmail());
            Long negozioGestore = gestore.getNegozio().getId();
            // il gestore prenota solo nel suo negozio (deciso 29/11): il negozioId del body deve coincidere
            if (!negozioGestore.equals(dati.negozioId()))
                throw new ResponseStatusException(HttpStatus.FORBIDDEN,
                        "Puoi prenotare solo nel tuo negozio (" + negozioGestore + "), non nel negozio " + dati.negozioId());
            Cliente cliente = accountService.getCliente(richiesta.emailCliente());
            Prenotazione prenotazione = prenotazioneService.creaPrenotazione(cliente, negozioGestore, dati);
            return new ResponseEntity<>(prenotazione, HttpStatus.CREATED);   // la POST restituisce l'oggetto inserito
        } catch (UtenteNonTrovatoException | NegozioNonTrovatoException | TipoMezzoNonTrovatoException e) {
            // UtenteNonTrovatoException: gestore non registrato oppure cliente con quell'email non registrato
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (IntervalloNonValidoException | NegozioChiusoException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (LimitePrenotazioniSuperatoException | DisponibilitaInsufficienteException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        } catch (PessimisticLockingFailureException | QueryTimeoutException | TransactionTimedOutException e) {
            // lock sul negozio non ottenuto entro il timeout della transazione: unchecked, rollback già fatto
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Il negozio " + dati.negozioId() + " sta gestendo altre prenotazioni, riprova tra poco", e);
        }
    }

    // — POST /api/gestore/prenotazioni/{id}/ritiro
    // Risposta: 200 con il pagamento registrato; 204 NO_CONTENT se il totale è 0 e quindi non c'è pagamento
    @PostMapping("/prenotazioni/{id}/ritiro")
    public ResponseEntity<Pagamento> ritiro(@PathVariable Long id, @RequestBody @Valid RichiestaRitiro richiesta) {
        try {
            Gestore gestore = accountService.getGestore(Utils.getEmail());
            Optional<Pagamento> pagamento = noleggioService.registraRitiro(gestore, id, richiesta);
            if (pagamento.isEmpty())
                return ResponseEntity.noContent().build();
            return ResponseEntity.ok(pagamento.get());
        } catch (UtenteNonTrovatoException | PrenotazioneNonTrovataException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (AccessoNegozioNegatoException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, e.getMessage(), e);
        } catch (StatoPrenotazioneNonValidoException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        } catch (OptimisticLockingFailureException e) {
            // un altro gestore ha registrato il ritiro nello stesso momento: la version è cambiata, rollback già fatto
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Il ritiro della prenotazione " + id + " è stato registrato nel frattempo da un altro gestore", e);
        }
    }

    // — POST /api/gestore/prenotazioni/{id}/riconsegna (@Version; penali rimandate, vedi CLAUDE.md)
    // Risposta: 200 con la prenotazione CONCLUSA.
    @PostMapping("/prenotazioni/{id}/riconsegna")
    public ResponseEntity<Prenotazione> riconsegna(@PathVariable Long id) {
        try {
            Gestore gestore = accountService.getGestore(Utils.getEmail());
            return ResponseEntity.ok(noleggioService.registraRiconsegna(gestore, id));
        } catch (UtenteNonTrovatoException | PrenotazioneNonTrovataException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (AccessoNegozioNegatoException e) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, e.getMessage(), e);
        } catch (StatoPrenotazioneNonValidoException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        } catch (OptimisticLockingFailureException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La prenotazione " + id + " è stata modificata nel frattempo, ricarica e riprova", e);
        }
    }

    // Fuori dal nucleo: annullamento da parte del negozio, calendario riconsegne,
    // quantità dei mezzi (MagazzinoService), proroga, trasferimento, accessori.
}
