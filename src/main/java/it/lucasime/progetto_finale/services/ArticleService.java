package it.lucasime.progetto_finale.services;

import java.io.IOException;
import java.security.Principal;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.concurrent.CompletableFuture;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import it.lucasime.progetto_finale.dtos.ArticleDTO;
import it.lucasime.progetto_finale.models.Article;
import it.lucasime.progetto_finale.models.Category;
import it.lucasime.progetto_finale.models.User;
import it.lucasime.progetto_finale.repositories.ArticleRepository;
import it.lucasime.progetto_finale.repositories.CategoryRepository;
import it.lucasime.progetto_finale.repositories.UserRepository;

@Service
public class ArticleService implements CrudService<ArticleDTO, Article, Long> {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ArticleRepository articleRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Autowired
    private ImageService imageService;

    @Override
    public List<ArticleDTO> readAll() {
        List<ArticleDTO> dtos = new ArrayList<ArticleDTO>();
        // converte ogni entity Article recuperata dal repository nel relativo DTO
        for (Article article : articleRepository.findAll()) {
            dtos.add(modelMapper.map(article, ArticleDTO.class));
        }
        return dtos;
    }

    @Override
    public ArticleDTO read(Long key) {
        // cerca l'articolo tramite id e gestisce il caso in cui non sia presente
        Optional<Article> optArticle = articleRepository.findById(key);
        if (optArticle.isPresent()) {
            return modelMapper.map(optArticle.get(), ArticleDTO.class);
        } else {
            throw new ResponseStatusException(HttpStatus.NOT_FOUND, "Article id=" + key + " not found");
        }
    }

    @Override
    public ArticleDTO create(Article article, Principal principal, MultipartFile file) {
        String url = "";

        // recupera dal SecurityContext l'utente che sta creando l'articolo
        Authentication authentication = SecurityContextHolder.getContext().getAuthentication();

        // associa all'articolo l'utente attualmente autenticato
        if (authentication != null) {
            CustomUserDetails userDetails = (CustomUserDetails) authentication.getPrincipal();

            User user = userRepository.findById(userDetails.getId())
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Utente autenticato non trovato"));

            article.setUser(user);
        }

        // se è presente un'immagine, la carica sul servizio cloud e ne recupera l'URL
        if (!file.isEmpty()) {
            try {
                CompletableFuture<String> futureUrl = imageService.saveImageOnCloud(file);
                url = futureUrl.get();
            } catch (Exception e) {
                e.printStackTrace();
            }
        }

        // un nuovo articolo rimane in attesa di revisione
        article.setIsAccepted(null);

        // salva l'articolo e converte l'entity persistita nel DTO da restituire
        ArticleDTO dto = modelMapper.map(articleRepository.save(article), ArticleDTO.class);
        if (!file.isEmpty()) {
            // memorizza nel database il riferimento all'immagine collegata all'articolo
            imageService.saveImageOnDB(url, article);
        }

        return dto;
    }

    @Override
    @Transactional
    public ArticleDTO update(
            Long key,
            Article updatedArticle,
            MultipartFile file) {

        Article article = ownedArticle(key);

        Long oldCategoryId = article.getCategory() == null
                ? null
                : article.getCategory().getId();

        Long newCategoryId = updatedArticle.getCategory() == null
                ? null
                : updatedArticle.getCategory().getId();

        boolean hasNewImage = file != null && !file.isEmpty();

        boolean changed = hasNewImage
                || !Objects.equals(article.getTitle(), updatedArticle.getTitle())
                || !Objects.equals(article.getSubtitle(), updatedArticle.getSubtitle())
                || !Objects.equals(article.getBody(), updatedArticle.getBody())
                || !Objects.equals(article.getPublishDate(), updatedArticle.getPublishDate())
                || !Objects.equals(oldCategoryId, newCategoryId);

        Category category = newCategoryId == null
                ? null
                : categoryRepository.findById(newCategoryId)
                        .orElseThrow(() -> new ResponseStatusException(
                                HttpStatus.NOT_FOUND,
                                "Categoria con id " + newCategoryId + " non trovata"));

        article.setTitle(updatedArticle.getTitle());
        article.setSubtitle(updatedArticle.getSubtitle());
        article.setBody(updatedArticle.getBody());
        article.setPublishDate(updatedArticle.getPublishDate());
        article.setCategory(category);

        if (hasNewImage) {
            String uploadedUrl;

            try {
                uploadedUrl = imageService.saveImageOnCloud(file).get();
            } catch (Exception exception) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Impossibile caricare la nuova immagine",
                        exception);
            }

            if (article.getImage() != null) {
                try {
                    imageService.deleteImage(article.getImage().getPath());
                } catch (IOException exception) {
                    throw new ResponseStatusException(
                            HttpStatus.BAD_GATEWAY,
                            "Impossibile eliminare l'immagine precedente",
                            exception);
                }
            }

            imageService.saveImageOnDB(uploadedUrl, article);
        }

        if (changed) {
            article.setIsAccepted(null);
        }

        return modelMapper.map(
                articleRepository.save(article),
                ArticleDTO.class);
    }

    @Override
    @Transactional
    public void delete(Long key) {
        Article article = ownedArticle(key);

        if (article.getImage() != null) {
            try {
                imageService.deleteImage(article.getImage().getPath());
            } catch (IOException exception) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_GATEWAY,
                        "Impossibile eliminare l'immagine dell'articolo",
                        exception);
            }
        }

        articleRepository.delete(article);
    }

    // ricerca per categoria
    public List<ArticleDTO> searchByCategory(Category category) {
        List<ArticleDTO> dtos = new ArrayList<ArticleDTO>();
        for (Article article : articleRepository.findByCategory(category)) {
            dtos.add(modelMapper.map(article, ArticleDTO.class));
        }
        return dtos;
    }

    // ricerca per autore
    public List<ArticleDTO> searchByAuthor(User user) {
        List<ArticleDTO> dtos = new ArrayList<ArticleDTO>();
        for (Article article : articleRepository.findByUser(user)) {
            dtos.add(modelMapper.map(article, ArticleDTO.class));
        }
        return dtos;
    }

    // restituisce solamente gli articoli già approvati dal revisore
    public List<ArticleDTO> readAccepted() {
        return toDTOs(articleRepository.findByIsAcceptedTrue());
    }

    // restituisce gli ultimi tre articoli approvati
    public List<ArticleDTO> readLatestAccepted() {
        return readAccepted().stream()
                .limit(3)
                .toList();
    }

    // restituisce gli articoli ancora in attesa di revisione
    public List<ArticleDTO> readPending() {
        return toDTOs(articleRepository.findByIsAcceptedIsNull());
    }

    // recupera un singolo articolo solamente se è già stato approvato
    public ArticleDTO readAccepted(Long id) {
        Article article = articleRepository.findByIdAndIsAcceptedTrue(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Articolo pubblicato con id " + id + " non trovato"));

        return modelMapper.map(article, ArticleDTO.class);
    }

    // recupera un singolo articolo solamente se è ancora da revisionare
    public ArticleDTO readPending(Long id) {
        Article article = articleRepository.findByIdAndIsAcceptedIsNull(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Articolo da revisionare con id " + id + " non trovato"));

        return modelMapper.map(article, ArticleDTO.class);
    }

    // cerca gli articoli di una categoria e mantiene solamente quelli approvati
    public List<ArticleDTO> searchAcceptedByCategory(Long categoryId) {
        Category category = categoryRepository.findById(categoryId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Categoria con id " + categoryId + " non trovata"));

        return toDTOs(
                articleRepository.findByCategory(category).stream()
                        .filter(article -> Boolean.TRUE.equals(article.getIsAccepted()))
                        .toList());
    }

    // cerca gli articoli di un autore e mantiene solamente quelli approvati
    public List<ArticleDTO> searchAcceptedByAuthor(Long userId) {
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utente con id " + userId + " non trovato"));

        return toDTOs(
                articleRepository.findByUser(user).stream()
                        .filter(article -> Boolean.TRUE.equals(article.getIsAccepted()))
                        .toList());
    }

    // tutti gli articoli apparteneti al writer autenticato
    public List<ArticleDTO> readByCurrentWriter() {
        return toDTOs(articleRepository.findByUser(currentUser()));
    }

    // Singolo articolo appartenete al writer autenticato
    public ArticleDTO readOwned(Long id) {
        return modelMapper.map(ownedArticle(id), ArticleDTO.class);
    }

    // converte una lista di articoli in DTO ordinandoli dal più recente
    private List<ArticleDTO> toDTOs(List<Article> articles) {
        return articles.stream()
                .map(article -> modelMapper.map(article, ArticleDTO.class))
                .sorted(Comparator.comparing(ArticleDTO::getPublishDate).reversed())
                .toList();
    }

    // registra l'esito della revisione di un articolo
    @Transactional
    public void setIsAccepted(Boolean result, Long id) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Articolo con id " + id + " non trovato"));

        // impedisce di modificare l'esito di un articolo già revisionato
        if (article.getIsAccepted() != null) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Questo articolo è già stato revisionato");
        }

        article.setIsAccepted(result);
        articleRepository.save(article);
    }

    // metodo ricerca full text che restituisce lista di articoli DTO
    public List<ArticleDTO> search(String keyword) {
        List<ArticleDTO> dtos = new ArrayList<ArticleDTO>();

        for (Article article : articleRepository.search(keyword)) {
            dtos.add(modelMapper.map(article, ArticleDTO.class));
        }

        return dtos;
    }

    // controllo su propietà degli articoli
    private User currentUser() {
        Authentication authentication = SecurityContextHolder
                .getContext()
                .getAuthentication();

        if (authentication == null
                || !(authentication.getPrincipal() instanceof CustomUserDetails userDetails)) {
            throw new ResponseStatusException(
                    HttpStatus.UNAUTHORIZED,
                    "Utente non autenticato");
        }

        return userRepository.findById(userDetails.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Utente autenticato non trovato"));
    }

    // controllo su propietà degli articoli
    private Article ownedArticle(Long id) {
        Article article = articleRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Articolo con id " + id + " non trovato"));

        User user = currentUser();

        if (article.getUser() == null
                || !Objects.equals(article.getUser().getId(), user.getId())) {
            throw new ResponseStatusException(
                    HttpStatus.FORBIDDEN,
                    "Non puoi gestire un articolo appartenente a un altro writer");
        }

        return article;
    }
}