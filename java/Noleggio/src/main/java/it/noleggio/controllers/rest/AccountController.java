package it.noleggio.controllers.rest;

import it.noleggio.entities.Cliente;
import it.noleggio.services.AccountService;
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
    // Postman: Authorization Bearer <token del cliente>, body { "nome": "Mario", "cognome": "Rossi", "telefono": "+393331234567" }
    // TODO:
    // - Cliente cliente = accountService.registra(richiesta, Utils.getEmail());
    // - 201 CREATED con il cliente creato (la POST restituisce l'oggetto inserito, commento del prof nel FakeStore);
    // - UtenteGiaRegistratoException → 409 CONFLICT;
    // - DataIntegrityViolationException (UNIQUE sull'email: due registrazioni contemporanee) → 409, ultima rete del DB;
    // - body non valido → 400 lo dà già @Valid.
    @PreAuthorize("hasAuthority('cliente')")
    @PostMapping
    public ResponseEntity<Cliente> registra(@RequestBody @Valid RichiestaRegistrazione richiesta) {
        throw new ResponseStatusException(HttpStatus.NOT_IMPLEMENTED, "TODO: AccountController.registra");
    }

    // TODO facoltativo: GET /api/clienti/me → accountService.getCliente(Utils.getEmail()), 404 se non registrato.
    // Serve al frontend per capire se dopo il login deve mostrare il form di registrazione.
}
