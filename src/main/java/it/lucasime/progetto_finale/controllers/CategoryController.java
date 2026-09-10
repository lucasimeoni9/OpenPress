package it.lucasime.progetto_finale.controllers;

// import org.modelmapper.ModelMapper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import it.lucasime.progetto_finale.dtos.CategoryDTO;
import it.lucasime.progetto_finale.models.Category;
import it.lucasime.progetto_finale.services.ArticleService;
import it.lucasime.progetto_finale.services.CategoryService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/categories")
public class CategoryController {

    @Autowired
    private ArticleService articleService;

    @Autowired
    private CategoryService categoryService;

    // @Autowired
    // private ModelMapper modelMapper;

    // Rotta per la ricerca dell'articolo in base alla categoria
    @GetMapping("/search/{id}")
    public String categorySearch(@PathVariable("id") Long id, Model viewModel) {
        CategoryDTO category = categoryService.read(id);

        viewModel.addAttribute("title", "Tutti gli articoli trovati per categoria " + category.getName());

        viewModel.addAttribute(
                "articles",
                articleService.searchAcceptedByCategory(id));

        return "article/index";
    }

    // Rotta per la creazione di una categoria
    @GetMapping("/create")
    public String categoryCreate(Model viewModel) {
        viewModel.addAttribute("title", "Crea una categoria");
        viewModel.addAttribute("category", new Category());
        return "category/create";
    }

    // Rotta per la memorizzazione di una categoria
    @PostMapping
    public String categoryStore(
            @Valid @ModelAttribute("category") Category category,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            Model viewModel) {

        // in caso di errori di validazione viene riproposto il form di creazione
        if (result.hasErrors()) {
            viewModel.addAttribute("title", "Crea una categoria");
            viewModel.addAttribute("category", category);
            return "category/create";
        }

        // salva la nuova categoria tramite il service
        categoryService.create(category, null, null);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Categoria aggiunta con successo!");

        return "redirect:/admin/dashboard";
    }

    // Rotta per la modifica di una categoria
    @GetMapping("/edit/{id}")
    public String categoryEdit(@PathVariable("id") Long id, Model viewModel) {
        viewModel.addAttribute("title", "Modifica categoria");
        viewModel.addAttribute("category", categoryService.read(id));
        return "category/update";
    }

    // Rotta per la memorizzazione delle modifiche
    @PostMapping("/update/{id}")
    public String categoryUpdate(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("category") Category category,
            BindingResult result,
            RedirectAttributes redirectAttributes,
            Model viewModel) {

        // in caso di errori di validazione viene riproposto il form di modifica
        if (result.hasErrors()) {
            viewModel.addAttribute("title", "Modifica categoria");
            viewModel.addAttribute("category", category);
            return "category/update";
        }

        // delega al service l'aggiornamento della categoria selezionata
        categoryService.update(id, category, null);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Categoria modificata con successo!");

        return "redirect:/admin/dashboard";
    }

    // Rotta per la cancellazione di una categoria
    @PostMapping("/delete/{id}")
    public String categoryDelete(
            @PathVariable("id") Long id,
            RedirectAttributes redirectAttributes) {

        categoryService.delete(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Categoria cancellata con successo!");

        return "redirect:/admin/dashboard";
    }
}