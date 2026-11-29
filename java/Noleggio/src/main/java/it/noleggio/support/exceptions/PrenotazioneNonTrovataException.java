package it.noleggio.support.exceptions;

public class PrenotazioneNonTrovataException extends Exception {
    public PrenotazioneNonTrovataException(Long id) { super("Nessuna prenotazione con id " + id); }
}