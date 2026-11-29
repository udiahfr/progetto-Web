package it.noleggio.services;

import it.noleggio.entities.*;
import it.noleggio.repositories.*;
import it.noleggio.support.exceptions.*;
import it.noleggio.support.richieste.RichiestaRitiro;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.Optional;

@Service
public class NoleggioService {
    @Value("${noleggio.anticipo-ritiro-minuti}")
    private long anticipoRitiroMinuti;
    @Value("${noleggio.tolleranza-ritiro-minuti}")
    private long tolleranzaRitiroMinuti;

    @Autowired
    private PrenotazioneRepository prenotazioneRepository;
    @Autowired
    private DocumentoRepository documentoRepository;
    @Autowired
    private PagamentoRepository pagamentoRepository;
    @Autowired
    private PrezzoService prezzoService;

    // Registrazione del ritiro in negozio: documento, ora di ritiro, pagamento e stato IN_CORSO.
    // Niente pagamenti da zero (CHECK importo > 0 nel DB): se il totale è 0 il pagamento non si registra
    // e il metodo restituisce un Optional vuoto (il controller risponde con la prenotazione)
    // Niente lock pessimistico: i mezzi sono già riservati alla creazione della prenotazione
    // --> resta il @Version per due gestori che registrano lo stesso ritiro
    @Transactional(rollbackFor = Exception.class)
    public Optional<Pagamento> registraRitiro(Gestore gestore, Long prenotazioneId, RichiestaRitiro richiesta)
            throws PrenotazioneNonTrovataException, AccessoNegozioNegatoException, StatoPrenotazioneNonValidoException {
        Prenotazione prenotazione = prenotazioneDelGestore(gestore, prenotazioneId);
        if (prenotazione.getStato() != StatoPrenotazione.PRENOTATA)
            throw new StatoPrenotazioneNonValidoException(prenotazioneId, "è " + prenotazione.getStato() + ", non si può ritirare");

        // Finestra di ritiro: da 30 minuti prima a 30 minuti dopo
        LocalDateTime adesso = LocalDateTime.now();
        if (adesso.isBefore(prenotazione.getInizio().minusMinutes(anticipoRitiroMinuti)))
            throw new StatoPrenotazioneNonValidoException(prenotazioneId,
                    "si può ritirare solo da " + anticipoRitiroMinuti + " minuti prima di " + prenotazione.getInizio());
        if (adesso.isAfter(prenotazione.getInizio().plusMinutes(tolleranzaRitiroMinuti)))
            throw new StatoPrenotazioneNonValidoException(prenotazioneId, "è scaduta: il ritiro era entro le "
                    + prenotazione.getInizio().plusMinutes(tolleranzaRitiroMinuti));

        // Prima scrittura, con flush subito: qui scatta il controllo del @Version
        prenotazione.setRitiroEffettivo(adesso);
        prenotazione.setStato(StatoPrenotazione.IN_CORSO);
        prenotazioneRepository.saveAndFlush(prenotazione);

        Documento documento = new Documento();
        documento.setCodice(richiesta.codiceDocumento().toUpperCase());
        documento.setNome(richiesta.nome());
        documento.setCognome(richiesta.cognome());
        documento.setPrenotazione(prenotazione);
        documentoRepository.save(documento);

        BigDecimal importo = prezzoService.totaleNoleggio(prenotazione);
        if (importo.signum() <= 0) return Optional.empty();

        Pagamento pagamento = new Pagamento();
        pagamento.setPrenotazione(prenotazione);
        pagamento.setGestore(gestore);
        pagamento.setCausale(CausalePagamento.RITIRO);
        pagamento.setMetodo(richiesta.metodo());
        pagamento.setImporto(importo);
        pagamento.setData(adesso);
        return Optional.of(pagamentoRepository.save(pagamento));   // la POST restituisce l'oggetto inserito
    }

    // Registrazione della riconsegna: ora di riconsegna e stato CONCLUSA
    @Transactional(rollbackFor = Exception.class)
    public Prenotazione registraRiconsegna(Gestore gestore, Long prenotazioneId)
            throws PrenotazioneNonTrovataException, AccessoNegozioNegatoException, StatoPrenotazioneNonValidoException {
        Prenotazione prenotazione = prenotazioneDelGestore(gestore, prenotazioneId);
        if (prenotazione.getStato() != StatoPrenotazione.IN_CORSO)
            throw new StatoPrenotazioneNonValidoException(prenotazioneId, "è " + prenotazione.getStato() + ", non si può riconsegnare");

        prenotazione.setRiconsegnaEffettiva(LocalDateTime.now());
        prenotazione.setStato(StatoPrenotazione.CONCLUSA);
        return prenotazioneRepository.saveAndFlush(prenotazione);   // @Version, come al ritiro
    }

    // La prenotazione deve esistere ed essere del negozio del gestore
    private Prenotazione prenotazioneDelGestore(Gestore gestore, Long prenotazioneId)
            throws PrenotazioneNonTrovataException, AccessoNegozioNegatoException {
        Optional<Prenotazione> risultato = prenotazioneRepository.findById(prenotazioneId);
        if (risultato.isEmpty()) throw new PrenotazioneNonTrovataException(prenotazioneId);
        Prenotazione prenotazione = risultato.get();
        if (!prenotazione.getNegozio().getId().equals(gestore.getNegozio().getId()))
            throw new AccessoNegozioNegatoException(prenotazioneId);
        return prenotazione;
    }
}