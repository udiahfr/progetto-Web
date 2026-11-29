package it.noleggio.support.exceptions;

public class StatoPrenotazioneNonValidoException extends Exception {   // 409
    public StatoPrenotazioneNonValidoException(Long prenotazioneId, String motivo) {
        super("La prenotazione " + prenotazioneId + " " + motivo);
    }
}
