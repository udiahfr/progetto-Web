package it.noleggio.support.richieste;

import it.noleggio.entities.MetodoPagamento;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

// Ritiro: documento e metodo di pagamento. L'importo lo calcola il server
public record RichiestaRitiro(
        @NotBlank @Pattern(regexp = "^[A-Za-z0-9]{5,20}$", message = "Codice documento non valido") String codiceDocumento,
        @NotBlank @Size(max = 50) String nome,
        @NotBlank @Size(max = 50) String cognome,
        @NotNull MetodoPagamento metodo
) {}