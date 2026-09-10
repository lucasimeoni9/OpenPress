package it.lucasime.progetto_finale.controllers;

import java.security.Principal;
import java.util.List;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import it.lucasime.progetto_finale.dtos.ArticleDTO;
import it.lucasime.progetto_finale.dtos.CategoryDTO;
import it.lucasime.progetto_finale.models.Article;
import it.lucasime.progetto_finale.models.Category;
import it.lucasime.progetto_finale.services.ArticleService;
import it.lucasime.progetto_finale.services.CrudService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/articles")
public class ArticleController {

    @Autowired
    @Qualifier("categoryService")
    private CrudService<CategoryDTO, Category, Long> categoryService;

    @Autowired
    private ArticleService articleService;

    // handler che mostra creazione articolo
    @GetMapping("create")
    public String articleCreate(Model viewModel) {

        viewModel.addAttribute("title", "Crea un articolo");

        viewModel.addAttribute("article", new Article());

        viewModel.addAttribute(
                "categories",
                categoryService.readAll());

        return "article/create";
    }

    // handler che mostra il form di modifica
    @GetMapping("/edit/{id}")
    public String articleEdit(
            @PathVariable("id") Long id,
            Model viewModel) {

        viewModel.addAttribute("title", "Modifica articolo");
        viewModel.addAttribute("article", articleService.readOwned(id));
        viewModel.addAttribute("categories", categoryService.readAll());

        return "article/edit";
    }

    // handler che salva la modifica di un articolo appartenete al writer
    @PostMapping("/update/{id}")
    public String articleUpdate(
            @PathVariable("id") Long id,
            @Valid @ModelAttribute("article") Article article,
            BindingResult result,
            @RequestParam(value = "file", required = false) MultipartFile file,
            RedirectAttributes redirectAttributes,
            Model viewModel) {

        if (result.hasErrors()) {
            ArticleDTO storedArticle = articleService.readOwned(id);

            article.setId(id);
            article.setImage(storedArticle.getImage());

            viewModel.addAttribute("title", "Modifica articolo");
            viewModel.addAttribute("article", article);
            viewModel.addAttribute("categories", categoryService.readAll());

            return "article/edit";
        }

        articleService.update(id, article, file);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Articolo modificato con successo");

        return "redirect:/writer/dashboard";
    }

    // handler che ancella un articolo appartenente al writer autenticato
    @PostMapping("/delete/{id}")
    public String articleDelete(
            @PathVariable("id") Long id,
            RedirectAttributes redirectAttributes) {

        articleService.delete(id);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Articolo cancellato con successo");

        return "redirect:/writer/dashboard";
    }

    // handler che salva l'articolo
    @PostMapping("save")
    public String articleStore(
            @Valid @ModelAttribute("article") Article article,
            BindingResult result,
            Principal principal,
            @RequestParam("file") MultipartFile file,
            RedirectAttributes redirectAttributes,
            Model viewModel) {

        // se la validazione fallisce, viene mostrato nuovamente il form con i dati
        // inseriti
        if (result.hasErrors()) {
            viewModel.addAttribute("title", "Crea un articolo");
            viewModel.addAttribute("article", article);
            viewModel.addAttribute("categories", categoryService.readAll());

            return "article/create";
        }

        // delega al service il salvataggio dell'articolo e dell'eventuale immagine
        articleService.create(article, principal, file);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Articolo aggiunto con successo");

        return "redirect:/";
    }

    // handler che mostra gli articoli
    @GetMapping
    public String articlesIndex(Model model) {
        model.addAttribute("title", "Tutti gli articoli");

        model.addAttribute("articles", articleService.readAccepted());
        return "article/index";
    }

    // handler dettaglio di un articolo
    @GetMapping("/detail/{id}")
    public String articleDetail(@PathVariable("id") Long id, Model model) {

        model.addAttribute("title", "Dettaglio articolo");
        model.addAttribute("article", articleService.readAccepted(id));
        return "article/detail";
    }

    // Dettaglio di un articolo appartenente al writer autenticato
    @GetMapping("/writer/detail/{id}")
    public String writerDetailArticle(
            @PathVariable("id") Long id,
            Model viewModel) {

        viewModel.addAttribute("title", "Dettaglio articolo");
        viewModel.addAttribute("article", articleService.readOwned(id));

        return "article/detail";
    }

    // Dettaglio dell'articolo per il revisore
    @GetMapping("/revisor/detail/{id}")
    public String revisorDetailArticle(
            @PathVariable("id") Long id,
            Model viewModel) {

        viewModel.addAttribute("title", "Article detail");
        viewModel.addAttribute("article", articleService.readPending(id));
        return "revisor/detail";
    }

    // Rotta per accettare o rifiutare l'articolo
    @PostMapping("/accept")
    public String articleSetAccepted(
            @RequestParam("action") String action,
            @RequestParam("articleId") Long articleId,
            RedirectAttributes redirectAttributes) {

        // in base all'azione ricevuta viene registrato l'esito della revisione
        if (action.equals("accept")) {
            articleService.setIsAccepted(true, articleId);
            redirectAttributes.addFlashAttribute(
                    "resultMessage",
                    "Articolo accettato!");
        } else if (action.equals("reject")) {
            articleService.setIsAccepted(false, articleId);
            redirectAttributes.addFlashAttribute(
                    "resultMessage",
                    "Articolo rifiutato!");
        } else {
            redirectAttributes.addFlashAttribute(
                    "resultMessage",
                    "Azione non corretta!");
        }

        return "redirect:/revisor/dashboard";
    }

    // rotta per la full text search
    @GetMapping("/search")
    public String articleSearch(@Param("keyword") String keyword, Model viewModel) {

        viewModel.addAttribute("title", "Tutti gli articoli trovati");

        // recupera gli articoli che corrispondono alla ricerca full text
        List<ArticleDTO> articles = articleService.search(keyword);

        // filtra i risultati mostrando solamente gli articoli già approvati
        List<ArticleDTO> acceptedArticles = articles.stream()
                .filter(article -> Boolean.TRUE.equals(article.getIsAccepted()))
                .collect(Collectors.toList());

        viewModel.addAttribute("articles", acceptedArticles);

        return "article/index";
    }
}