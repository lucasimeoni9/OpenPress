package it.lucasime.progetto_finale.controllers;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.HttpSessionSecurityContextRepository;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import it.lucasime.progetto_finale.dtos.UserDTO;
import it.lucasime.progetto_finale.models.User;
import it.lucasime.progetto_finale.services.ArticleService;
import it.lucasime.progetto_finale.services.CareerRequestService;
import it.lucasime.progetto_finale.services.CategoryService;
import it.lucasime.progetto_finale.services.UserService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;

@Controller
public class UserController {

    @Autowired
    private UserService userService;

    @Autowired
    private ArticleService articleService;

    @Autowired
    private CareerRequestService careerRequestService;

    @Autowired
    private CategoryService categoryService;

    @Autowired
    private AuthenticationManager authenticationManager;

    // repository utilizzato per salvare il SecurityContext nella sessione HTTP
    private final SecurityContextRepository securityContextRepository = new HttpSessionSecurityContextRepository();

    // rotta principale che mostra gli ultimi articoli pubblicati
    @GetMapping("/")
    public String home(Model model) {

        model.addAttribute("articles", articleService.readLatestAccepted());

        return "home";
    }

    // Handler che mostra il form di registrazione
    @GetMapping("/register")
    public String register(Model model) {

        model.addAttribute("user", new UserDTO());

        return "auth/register";
    }

    // Handler che mostra il form di login personalizzato
    @GetMapping("/login")
    public String login() {
        return "auth/login";
    }

    // Handler che salva e autentica il nuovo utente
    @PostMapping("/register/save")
    public String registration(
            @Valid @ModelAttribute("user") UserDTO userDTO,
            BindingResult result,
            Model model,
            RedirectAttributes redirectAttributes,
            HttpServletRequest request,
            HttpServletResponse response) {

        // controlla che l'email inserita non sia già associata a un account
        User existingUser = userService.findUserByEmail(userDTO.getEmail());

        if (existingUser != null
                && existingUser.getEmail() != null
                && !existingUser.getEmail().isEmpty()) {

            result.rejectValue(
                    "email",
                    null,
                    "Esiste già un account registrato con questa email");
        }

        if (result.hasErrors()) {

            model.addAttribute("user", userDTO);

            return "auth/register";
        }

        // Salva l'utente nel database
        userService.saveUser(userDTO);

        // Effettua automaticamente il login
        authenticateUserAndSetSession(
                userDTO,
                request,
                response);

        // Messaggio disponibile dopo il redirect
        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Registrazione avvenuta!");

        // Reindirizza alla home
        return "redirect:/";
    }

    // Autentica l'utente e salva l'autenticazione nella sessione
    private void authenticateUserAndSetSession(
            UserDTO userDTO,
            HttpServletRequest request,
            HttpServletResponse response) {

        // crea un token contenente le credenziali inserite durante la registrazione
        UsernamePasswordAuthenticationToken authenticationToken = UsernamePasswordAuthenticationToken.unauthenticated(
                userDTO.getEmail(),
                userDTO.getPassword());

        // richiede a Spring Security di autenticare le credenziali
        Authentication authentication = authenticationManager.authenticate(authenticationToken);

        SecurityContext context = SecurityContextHolder.createEmptyContext();

        context.setAuthentication(authentication);

        SecurityContextHolder.setContext(context);

        // salva il contesto autenticato nella sessione per mantenere il login
        securityContextRepository.saveContext(
                context,
                request,
                response);
    }

    // ricerca articolo in base all'autore
    @GetMapping("/search/{id}")
    public String userArticlesSearch(@PathVariable("id") Long id, Model model) {
        // recupera l'autore utilizzato per costruire il titolo della pagina
        User user = userService.find(id);
        model.addAttribute("title", "Tutti gli articoli trovati per utente " + user.getUsername());
        model.addAttribute(
                "articles",
                articleService.searchAcceptedByAuthor(id));

        return "article/index";

    }

    // Rotta per la dashboard dell'admin
    @GetMapping("/admin/dashboard")
    public String adminDashboard(Model model) {
        model.addAttribute("title", "Richieste ricevute");
        model.addAttribute("requests", careerRequestService.findPending());
        model.addAttribute("categories", categoryService.readAll());
        return "admin/dashboard";
    }

    // Rotta per la dashboard del revisore
    @GetMapping("/revisor/dashboard")
    public String revisorDashboard(Model model) {
        model.addAttribute("title", "Articoli da revisionare");
        model.addAttribute(
                "articles",
                articleService.readPending());
        return "revisor/dashboard";
    }

    // Rotta per la dashboard del writer
    @GetMapping("/writer/dashboard")
    public String writerDashboard(Model model) {
        model.addAttribute("title", "I tuoi articoli");
        model.addAttribute("articles", articleService.readByCurrentWriter());

        return "writer/dashboard";
    }
}