package it.noleggio.services;

import it.noleggio.entities.*;
import it.noleggio.repositories.*;
import it.noleggio.support.exceptions.*;
import it.noleggio.support.richieste.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

// TODO da rivedere
@Service
public class PrenotazioneService {
    @Value("${noleggio.max-prenotazioni-attive}")
    private long maxPrenotazioniAttive;
    @Value("${noleggio.max-mezzi-per-prenotazione}")
    private int maxMezziPerPrenotazione;

    @Autowired
    private NegozioRepository negozioRepository;
    @Autowired
    private TipoMezzoRepository tipoMezzoRepository;
    @Autowired
    private PrenotazioneRepository prenotazioneRepository;
    @Autowired
    private DisponibilitaService disponibilitaService;
    @Autowired
    private PrezzoService prezzoService;

    // Stesso metodo per online e banco. Il cliente lo passa il controller
    // (online dal token, al banco lo indica il gestore); il negozio online lo sceglie il cliente,
    // al banco è quello del gestore, quindi un gestore non può prenotare in un altro negozio.
    @Transactional(isolation = Isolation.READ_COMMITTED, rollbackFor = Exception.class, timeout = 10)
    public Prenotazione creaPrenotazione(Cliente cliente, Long negozioId, RichiestaPrenotazione richiesta)
            throws NegozioNonTrovatoException, IntervalloNonValidoException, NegozioChiusoException,
            LimitePrenotazioniSuperatoException, TipoMezzoNonTrovatoException,
            DisponibilitaInsufficienteException {

        // I seguenti metodi devono essere eseguiti in questo ordine:

        // 1. PRIMA QUERY IN ASSOLUTO: lock sul negozio. Il cliente che arriva secondo aspetta il commit del primo
        Optional<Negozio> risultato = negozioRepository.findByIdPerAggiornamento(negozioId);
        if (risultato.isEmpty()) throw new NegozioNonTrovatoException(negozioId);
        Negozio negozio = risultato.get();

        LocalDateTime inizio = richiesta.inizio();
        LocalDateTime fine = richiesta.fine();

        // 2. Intervallo e orari di apertura
        disponibilitaService.controllaIntervallo(inizio, fine); // lancia IntervalloNonValidoException
        disponibilitaService.controllaApertura(negozio, inizio, fine); // lancia NegozioChiusoException

        // 3. Limiti per cliente
        int totaleMezzi = 0;
        for (int quantita : richiesta.mezzi().values()) totaleMezzi += quantita;
        if (totaleMezzi > maxMezziPerPrenotazione)
            throw new LimitePrenotazioniSuperatoException("Si possono prenotare al massimo "
                    + maxMezziPerPrenotazione + " mezzi, ne sono stati richiesti " + totaleMezzi);
        if (prenotazioneRepository.contaPrenotazioniAttive(cliente, disponibilitaService.limiteScadenza()) >= maxPrenotazioniAttive)
            throw new LimitePrenotazioniSuperatoException("Il cliente " + cliente.getEmail()
                    + " ha già " + maxPrenotazioniAttive + " prenotazioni attive");

        // 4. Dagli id ai tipi di mezzo
        Map<TipoMezzo, Integer> mezzi = new HashMap<>();
        for (Map.Entry<Long, Integer> voce : richiesta.mezzi().entrySet()) {
            Optional<TipoMezzo> tipo = tipoMezzoRepository.findById(voce.getKey());
            if (tipo.isEmpty()) throw new TipoMezzoNonTrovatoException(voce.getKey());
            mezzi.put(tipo.get(), voce.getValue());
        }

        // 5. Disponibilità contata con una query, DOPO il lock: vede anche le prenotazioni appena committate
        disponibilitaService.controllaDisponibilita(negozio, mezzi, inizio, fine); // lancia DisponibilitaInsufficienteException

        // 6. Costruzione: i campi vengono mandati dal server
        Prenotazione prenotazione = new Prenotazione();
        prenotazione.setCliente(cliente);
        prenotazione.setNegozio(negozio);
        prenotazione.setInizio(inizio);
        prenotazione.setFine(fine);
        prenotazione.setStato(StatoPrenotazione.PRENOTATA);
        for (Map.Entry<TipoMezzo, Integer> voce : mezzi.entrySet()) {
            MezziInPrenotazione riga = new MezziInPrenotazione();
            riga.setPrenotazione(prenotazione);   // lato con la FK: senza questo prenotazione_id resta null
            riga.setTipoMezzo(voce.getKey());
            riga.setQuantita(voce.getValue());
            riga.setPrezzoUnitario(prezzoService.prezzoUnitario(voce.getKey(), inizio, fine)); // prezzo unitario si salva adesso
            prenotazione.getMezzi().add(riga);
        }
        // grazie a cascade = PERSIST (nella entity Prenotazione): con un solo save si salvano anche le righe
        return prenotazioneRepository.save(prenotazione);
        // TODO 7. Al commit il lock si libera; l'email di conferma si manderà DOPO (EmailService)
    }
}