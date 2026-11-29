package it.noleggio.repositories;

import it.noleggio.entities.Negozio;
import jakarta.persistence.*;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface NegozioRepository extends JpaRepository<Negozio, Long> {
    // Operazione di ricerca per aggiornamento: restituisce il negozio con id specificato, con lock per aggiornamento
    // Chi arriva secondo aspetta il commit del primo
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT n FROM Negozio n WHERE n.id = :id")
    Optional<Negozio> findByIdPerAggiornamento(@Param("id") Long id);
}
