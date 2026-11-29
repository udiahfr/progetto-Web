package it.noleggio.services;

import it.noleggio.entities.*;
import it.noleggio.repositories.*;
import it.noleggio.support.exceptions.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.*;
import java.util.*;

@Service
public class NegozioService {
    @Autowired
    private NegozioRepository negozioRepository;
    @Autowired
    private OrarioRepository orarioRepository;
    @Autowired
    private TipoMezzoRepository tipoMezzoRepository;
    @Autowired
    private DisponibilitaService disponibilitaService;

    @Transactional(readOnly = true)
    public Negozio getNegozio(Long id) throws NegozioNonTrovatoException {
        Optional<Negozio> risultato = negozioRepository.findById(id);
        if (risultato.isEmpty()) throw new NegozioNonTrovatoException(id);
        return risultato.get();
    }

    @Transactional(readOnly = true)
    public List<Orario> orariNegozio(Long id) throws NegozioNonTrovatoException {
        return orarioRepository.findByNegozioOrderByGiorno(getNegozio(id));
    }

    // Listino: pochi tipi di mezzo, quindi niente paginazione
    @Transactional(readOnly = true)
    public List<TipoMezzo> listino() {
        return tipoMezzoRepository.findAll();
    }

    // Tutti i negozi: il front end li disegna sulla mappa
    @Transactional(readOnly = true)
    public List<Negozio> tuttiINegozi() {
        return negozioRepository.findAll();
    }

    // Ricerca dei negozi che soddisfano la richiesta: aperti a ritiro e riconsegna, con abbastanza mezzi.
    // È un suggerimento: alla prenotazione la disponibilità si ricontrolla con il lock.
    // Non è paginata: i negozi sono pochi
    @Transactional(readOnly = true)
    public List<Negozio> cercaNegoziDisponibili(LocalDateTime inizio, LocalDateTime fine, Map<Long, Integer> richiesta)
            throws IntervalloNonValidoException, TipoMezzoNonTrovatoException {
        disponibilitaService.controllaIntervallo(inizio, fine);
        Map<TipoMezzo, Integer> mezzi = disponibilitaService.caricaTipi(richiesta);

        List<Negozio> risultato = new ArrayList<>();
        for (Negozio negozio : negozioRepository.findAll()) {
            if (disponibilitaService.apertoPerIntervallo(negozio, inizio, fine)
                    && disponibilitaService.disponibile(negozio, mezzi, inizio, fine))
                risultato.add(negozio);
        }
        return risultato;
    }

    // Ricerca negozi con disponibilità: primo orario utile nello stesso negozio, stessa durata,
    // spostando il ritiro di 30 minuti alla volta nella stessa giornata
    @Transactional(readOnly = true)
    public Optional<LocalDateTime> primoOrarioUtile(Long negozioId, LocalDateTime inizio, LocalDateTime fine,
                                                    Map<Long, Integer> richiesta)
            throws NegozioNonTrovatoException, IntervalloNonValidoException, TipoMezzoNonTrovatoException {
        disponibilitaService.controllaIntervallo(inizio, fine); // se non va bene viene lanciata l'eccezione
        Negozio negozio = getNegozio(negozioId);
        Map<TipoMezzo, Integer> mezzi = disponibilitaService.caricaTipi(richiesta);
        Duration durata = Duration.between(inizio, fine);

        for (LocalDateTime prova = inizio; prova.toLocalDate().equals(inizio.toLocalDate()); prova = prova.plusMinutes(30)) {
            LocalDateTime provaFine = prova.plus(durata);
            if (disponibilitaService.apertoPerIntervallo(negozio, prova, provaFine)
                    && disponibilitaService.disponibile(negozio, mezzi, prova, provaFine))
                return Optional.of(prova);
        }
        return Optional.empty();   // nessun orario utile oggi: errore
    }
}