package it.lucasime.progetto_finale.repositories;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.ListCrudRepository;
import org.springframework.data.repository.query.Param;

import it.lucasime.progetto_finale.models.Article;
import it.lucasime.progetto_finale.models.Category;
import it.lucasime.progetto_finale.models.User;

public interface ArticleRepository extends ListCrudRepository<Article, Long> {

    List<Article> findByCategory(Category category);

    List<Article> findByUser(User user);

    // recupera gli articoli ancora in attesa di revisione
    List<Article> findByIsAcceptedIsNull();

    // recupera gli articoli approvati e quindi pubblicabili
    List<Article> findByIsAcceptedTrue();

    // recupera gli articoli rifiutati dal revisore
    List<Article> findByIsAcceptedFalse();

    // cerca un articolo tramite id solamente tra quelli approvati
    Optional<Article> findByIdAndIsAcceptedTrue(Long id);

    // cerca un articolo tramite id solamente tra quelli ancora da revisionare
    Optional<Article> findByIdAndIsAcceptedIsNull(Long id);

    @Query("SELECT a FROM Article a WHERE " +
            "LOWER(a.title) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(a.subtitle) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(a.user.username) LIKE LOWER(CONCAT('%', :searchTerm, '%')) OR " +
            "LOWER(a.category.name) LIKE LOWER(CONCAT('%', :searchTerm, '%'))")

    // metodo per ricerca full text
    List<Article> search(@Param("searchTerm") String searchTerm);
}