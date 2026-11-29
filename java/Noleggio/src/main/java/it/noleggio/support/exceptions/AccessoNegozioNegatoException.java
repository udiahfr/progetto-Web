package it.noleggio.support.exceptions;

public class AccessoNegozioNegatoException extends Exception {
    public AccessoNegozioNegatoException(Long prenotazioneId) {
        super("La prenotazione " + prenotazioneId + " non appartiene al negozio del gestore");
    }
}