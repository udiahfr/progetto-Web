package it.noleggio.services;

import it.noleggio.entities.*;
import it.noleggio.repositories.*;
import it.noleggio.support.exceptions.*;
import it.noleggio.support.richieste.*;
import org.springframework.beans.factory.annotation.*;
import org.springframework.data.domain.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.*;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.*;


@Service
public class PrenotazioneService {
    @Value("${noleggio.max-prenotazioni-attive}")
    private long maxPrenotazioniAttive;
    @Value("${noleggio.max-mezzi-per-prenotazione}")
    private int maxMezziPerPrenotazione;
    @Value("${noleggio.anticipo-annullamento-ore}")
    private long anticipoAnnullamentoOre;

    // sortBy non è libero: solo questi campi
    private static final List<String> CAMPI_ORDINAMENTO = List.of("id", "inizio", "fine", "stato");

    @Autowired
    private NegozioRepository negozioRepository;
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
        Map<TipoMezzo, Integer> mezzi = disponibilitaService.caricaTipi(richiesta.mezzi());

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

    // Le mie prenotazioni (area del cliente), paginate
    @Transactional(readOnly = true)
    public List<Prenotazione> prenotazioniCliente(Cliente cliente, int pageNumber, int pageSize, String sortBy)
            throws ParametriRicercaNonValidiException {
        controllaPaginazione(pageNumber, pageSize);
        if (!CAMPI_ORDINAMENTO.contains(sortBy))
            throw new ParametriRicercaNonValidiException("sortBy deve essere uno tra " + CAMPI_ORDINAMENTO);
        Pageable paging = PageRequest.of(pageNumber, pageSize, Sort.by(sortBy));
        return prenotazioneRepository.findByCliente(cliente, paging).getContent();
    }

    // Elenco del gestore: solo il suo negozio; di default le prenotazioni di oggi.
    // Il filtro sullo stato usa la scadenza calcolata (§4.8): PRENOTATA = non scaduta,
    // SCADUTA = scritta dal job oppure PRENOTATA con ritiro + tolleranza già passati
    @Transactional(readOnly = true)
    public List<Prenotazione> prenotazioniNegozio(Gestore gestore, StatoPrenotazione stato, LocalDate data,
                                                  String testo, int pageNumber, int pageSize)
            throws ParametriRicercaNonValidiException {
        controllaPaginazione(pageNumber, pageSize);
        LocalDate giorno = (data == null) ? LocalDate.now() : data;
        String cerca = (testo == null || testo.isBlank()) ? null : testo.trim();
        Pageable paging = PageRequest.of(pageNumber, pageSize, Sort.by("inizio"));
        return prenotazioneRepository.cercaPerGestore(gestore.getNegozio(), stato,
                giorno.atStartOfDay(), giorno.plusDays(1).atStartOfDay(), cerca,
                disponibilitaService.limiteScadenza(), paging).getContent();
    }

    // Senza questo controllo PageRequest.of lancerebbe IllegalArgumentException (500 invece di 400)
    private void controllaPaginazione(int pageNumber, int pageSize) throws ParametriRicercaNonValidiException {
        if (pageNumber < 0)
            throw new ParametriRicercaNonValidiException("pageNumber deve essere >= 0, ricevuto " + pageNumber);
        if (pageSize < 1)
            throw new ParametriRicercaNonValidiException("pageSize deve essere >= 1, ricevuto " + pageSize);
    }

    // Annullamento del cliente: fino a 3 ore prima del ritiro, e non se è scaduta (condizione calcolata, §4.8).
    // Il @Version fa vincere solo la prima operazione.
    @Transactional(rollbackFor = Exception.class)
    public Prenotazione annulla(Cliente cliente, Long prenotazioneId)
            throws PrenotazioneNonTrovataException, StatoPrenotazioneNonValidoException {
        Optional<Prenotazione> risultato = prenotazioneRepository.findById(prenotazioneId);
        // Una prenotazione di un altro cliente risponde "non trovata": non si rivela che esiste
        if (risultato.isEmpty() || !risultato.get().getCliente().getId().equals(cliente.getId()))
            throw new PrenotazioneNonTrovataException(prenotazioneId);
        Prenotazione prenotazione = risultato.get();

        if (prenotazione.getStato() != StatoPrenotazione.PRENOTATA)
            throw new StatoPrenotazioneNonValidoException(prenotazioneId, "è " + prenotazione.getStato() + ", non si può annullare");
        if (prenotazione.getInizio().isBefore(disponibilitaService.limiteScadenza()))
            throw new StatoPrenotazioneNonValidoException(prenotazioneId, "è scaduta: il ritiro era previsto per le "
                    + prenotazione.getInizio() + ", non si può annullare");
        if (LocalDateTime.now().isAfter(prenotazione.getInizio().minusHours(anticipoAnnullamentoOre)))
            throw new StatoPrenotazioneNonValidoException(prenotazioneId,
                    "si può annullare fino a " + anticipoAnnullamentoOre + " ore prima del ritiro");

        prenotazione.setStato(StatoPrenotazione.ANNULLATA);
        prenotazione.setMotivoAnnullamento(MotivoAnnullamento.CLIENTE);
        return prenotazioneRepository.saveAndFlush(prenotazione);
    }
}