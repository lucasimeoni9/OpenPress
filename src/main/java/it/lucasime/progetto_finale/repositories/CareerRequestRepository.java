package it.lucasime.progetto_finale.repositories;

import java.util.List;

import org.springframework.data.repository.CrudRepository;

import it.lucasime.progetto_finale.models.CareerRequest;

public interface CareerRequestRepository extends CrudRepository<CareerRequest, Long> {

    // recupera le richieste ancora in attesa di valutazione
    List<CareerRequest> findByIsCheckedFalse();

    // verifica se esiste già una richiesta pendente dello stesso utente per lo
    // stesso ruolo
    boolean existsByUserIdAndRoleIdAndIsCheckedFalse(Long userId, Long roleId);

    // conta le richieste che devono ancora essere gestite
    long countByIsCheckedFalse();
}