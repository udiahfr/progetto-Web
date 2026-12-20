package it.noleggio.controllers.rest;

import it.noleggio.entities.Cliente;
import it.noleggio.entities.Prenotazione;
import it.noleggio.services.AccountService;
import it.noleggio.services.PrenotazioneService;
import it.noleggio.support.authentication.Utils;
import it.noleggio.support.exceptions.*;
import it.noleggio.support.richieste.RichiestaPrenotazione;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.dao.PessimisticLockingFailureException;
import org.springframework.dao.QueryTimeoutException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.transaction.TransactionTimedOutException;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

// Area del cliente: prenotare, vedere le proprie prenotazioni, annullarle.
// Il cliente si ricava sempre dall'email del token: nessun endpoint riceve l'id del cliente.
// Solo il ruolo cliente: @PreAuthorize sulla classe vale per tutti i metodi (attivo grazie a @EnableMethodSecurity).
@RestController
@RequestMapping("/api/prenotazioni")
@PreAuthorize("hasAuthority('cliente')")
public class PrenotazioneController {
    @Autowired
    private PrenotazioneService prenotazioneService;
    @Autowired
    private AccountService accountService;

    // Prenotazione online: il cliente si legge PRIMA di creaPrenotazione, in una transazione a parte:
    // dentro creaPrenotazione la prima query deve essere il lock sul negozio.
    @PostMapping
    public ResponseEntity<Prenotazione> crea(@RequestBody @Valid RichiestaPrenotazione richiesta) {
        try {
            Cliente cliente = accountService.getCliente(Utils.getEmail());
            Prenotazione prenotazione = prenotazioneService.creaPrenotazione(cliente, richiesta.negozioId(), richiesta);
            // TODO email di conferma: qui, dopo il commit (EmailService)
            return new ResponseEntity<>(prenotazione, HttpStatus.CREATED);   // la POST restituisce l'oggetto inserito
        } catch (UtenteNonTrovatoException | NegozioNonTrovatoException | TipoMezzoNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (IntervalloNonValidoException | NegozioChiusoException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        } catch (LimitePrenotazioniSuperatoException | DisponibilitaInsufficienteException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        } catch (PessimisticLockingFailureException | QueryTimeoutException | TransactionTimedOutException e) {
            // lock sul negozio non ottenuto entro il timeout della transazione: unchecked, rollback già fatto
            throw new ResponseStatusException(HttpStatus.SERVICE_UNAVAILABLE,
                    "Il negozio " + richiesta.negozioId() + " sta gestendo altre prenotazioni, riprova tra poco", e);
        }
    }

    // Le mie prenotazioni, paginate. GET senza body: i parametri arrivano in query string
    @GetMapping("/mie")
    public ResponseEntity<List<Prenotazione>> mie(@RequestParam(defaultValue = "0") int pageNumber,
                                                  @RequestParam(defaultValue = "10") int pageSize,
                                                  @RequestParam(defaultValue = "id") String sortBy) {
        try {
            Cliente cliente = accountService.getCliente(Utils.getEmail());
            // lista vuota se non ci sono prenotazioni: è un 200, non un errore
            return ResponseEntity.ok(prenotazioneService.prenotazioniCliente(cliente, pageNumber, pageSize, sortBy));
        } catch (UtenteNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (ParametriRicercaNonValidiException e) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, e.getMessage(), e);
        }
    }

    // Annullamento da parte del cliente (@Version sulla prenotazione)
    @PostMapping("/{id}/annulla")
    public ResponseEntity<Prenotazione> annulla(@PathVariable Long id) {
        try {
            Cliente cliente = accountService.getCliente(Utils.getEmail());
            return ResponseEntity.ok(prenotazioneService.annulla(cliente, id));
        } catch (UtenteNonTrovatoException | PrenotazioneNonTrovataException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        } catch (StatoPrenotazioneNonValidoException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        } catch (OptimisticLockingFailureException e) {
            // un'altra operazione (es. il gestore) ha modificato la prenotazione nello stesso momento
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "La prenotazione " + id + " è stata modificata nel frattempo, ricarica e riprova", e);
        }
    }
}
