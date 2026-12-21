package it.noleggio.controllers.rest;

import it.noleggio.entities.Cliente;
import it.noleggio.services.AccountService;
import it.noleggio.support.authentication.Utils;
import it.noleggio.support.exceptions.UtenteGiaRegistratoException;
import it.noleggio.support.exceptions.UtenteNonTrovatoException;
import it.noleggio.support.richieste.RichiestaRegistrazione;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

// F1 (Analisi §3, §11.3): registrazione del profilo del cliente nel nostro DB.
// Il cliente si registra prima su Keycloak (pagina di registrazione del realm); poi il frontend chiama
// POST /api/clienti con nome, cognome e telefono. L'email NON arriva dal body: si prende dal token (Utils.getEmail()).
@RestController
@RequestMapping("/api/clienti")
public class AccountController {
    @Autowired
    private AccountService accountService;

    // POST /api/clienti — body: RichiestaRegistrazione
    @PreAuthorize("hasAuthority('cliente')")
    @PostMapping
    public ResponseEntity<Cliente> registra(@RequestBody @Valid RichiestaRegistrazione richiesta) {
        try {
            Cliente cliente = accountService.registra(richiesta, Utils.getEmail());
            return new ResponseEntity<>(cliente, HttpStatus.CREATED);   // la POST restituisce l'oggetto inserito
        } catch (UtenteGiaRegistratoException e) {
            throw new ResponseStatusException(HttpStatus.CONFLICT, e.getMessage(), e);
        }
    }

    // Serve al frontend per capire se dopo il login deve mostrare il form di registrazione.
    @PreAuthorize("hasAuthority('cliente')")
    @GetMapping("/me")
    public ResponseEntity<Cliente> me() {
        try {
            return ResponseEntity.ok(accountService.getCliente(Utils.getEmail()));
        } catch (UtenteNonTrovatoException e) {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, e.getMessage(), e);
        }
    }
}
