package it.lucasime.progetto_finale.services;

import java.security.Principal;
import java.util.ArrayList;
import java.util.List;

import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.server.ResponseStatusException;

import it.lucasime.progetto_finale.dtos.CategoryDTO;
import it.lucasime.progetto_finale.models.Article;
import it.lucasime.progetto_finale.models.Category;
import it.lucasime.progetto_finale.repositories.CategoryRepository;

@Service
public class CategoryService implements CrudService<CategoryDTO, Category, Long> {

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private ModelMapper modelMapper;

    @Override
    public List<CategoryDTO> readAll() {
        List<CategoryDTO> dtos = new ArrayList<CategoryDTO>();

        // converte tutte le categorie recuperate dal repository nei relativi DTO
        for (Category category : categoryRepository.findAll()) {
            dtos.add(modelMapper.map(category, CategoryDTO.class));
        }

        return dtos;
    }

    @Override
    public CategoryDTO read(Long key) {
        // recupera una categoria tramite id e la converte in DTO
        return modelMapper.map(categoryRepository.findById(key), CategoryDTO.class);
    }

    @Override
    public CategoryDTO create(Category model, Principal principal, MultipartFile file) {
        // salva una nuova categoria e restituisce il relativo DTO
        return modelMapper.map(
                categoryRepository.save(model),
                CategoryDTO.class);
    }

    @Override
    public CategoryDTO update(Long key, Category model, MultipartFile file) {
        // verifica l'esistenza della categoria prima di eseguire l'aggiornamento
        if (categoryRepository.existsById(key)) {
            // mantiene l'id della categoria che deve essere aggiornata
            model.setId(key);
            return modelMapper.map(
                    categoryRepository.save(model),
                    CategoryDTO.class);
        } else {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Categoria con id " + key + " non trovata");
        }
    }

    @Override
    @Transactional
    // elimina una categoria senza eliminare gli articoli ad essa collegati
    public void delete(Long id) {
        if (categoryRepository.existsById(id)) {
            Category category = categoryRepository.findById(id)
                    .orElseThrow(() -> new ResponseStatusException(
                            HttpStatus.NOT_FOUND,
                            "Categoria con id " + id + " non trovata"));

            // rimuove il collegamento alla categoria dagli articoli prima della
            // cancellazione
            if (category.getArticles() != null) {
                Iterable<Article> articles = category.getArticles();

                for (Article article : articles) {
                    article.setCategory(null);
                }
            }

            categoryRepository.deleteById(id);
        } else {
            throw new ResponseStatusException(
                    HttpStatus.NOT_FOUND,
                    "Categoria con id " + id + " non trovata");
        }
    }
}