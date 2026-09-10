package it.lucasime.progetto_finale.controllers;

import java.security.Principal;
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

import it.lucasime.progetto_finale.models.CareerRequest;
import it.lucasime.progetto_finale.models.User;
import it.lucasime.progetto_finale.services.CareerRequestService;
import it.lucasime.progetto_finale.services.UserService;
import jakarta.validation.Valid;

@Controller
@RequestMapping("/operations")
public class OperationController {

    @Autowired
    private CareerRequestService careerRequestService;

    @Autowired
    private UserService userService;

    // Rotta per la creazione di una richiesta di collaborazione
    @GetMapping("/career/request")
    public String careerRequestCreate(Model viewModel) {
        viewModel.addAttribute("title", "Inserisci la tua richiesta");
        viewModel.addAttribute("careerRequest", new CareerRequest());

        // mostra nel form solamente i ruoli che possono essere richiesti dall'utente
        viewModel.addAttribute("roles", careerRequestService.findRequestableRoles());

        return "career/requestForm";
    }

    // Rotta per il salvataggio di una richiesta di ruolo
    @PostMapping("/career/request/save")
    public String careerRequestStore(
            @Valid @ModelAttribute("careerRequest") CareerRequest careerRequest,
            BindingResult result,
            Principal principal,
            RedirectAttributes redirectAttributes,
            Model viewModel) {

        // se la richiesta non supera la validazione viene mostrato nuovamente il form
        if (result.hasErrors()) {
            viewModel.addAttribute("title", "Inserisci la tua richiesta");
            viewModel.addAttribute("roles", careerRequestService.findRequestableRoles());
            return "career/requestForm";
        }

        // recupera l'utente autenticato tramite l'email presente nel Principal
        User user = userService.findUserByEmail(principal.getName());

        // impedisce richieste duplicate o relative a un ruolo già posseduto
        if (careerRequestService.isRoleAlreadyAssigned(user, careerRequest)) {
            redirectAttributes.addFlashAttribute(
                    "errorMessage",
                    "Possiedi già questo ruolo oppure hai già una richiesta in attesa");

            return "redirect:/";
        }

        // salva la richiesta associandola all'utente autenticato
        careerRequestService.save(careerRequest, user);

        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Richiesta inviata con successo");

        return "redirect:/";
    }

    // Rotta per il dettaglio di una richiesta
    @GetMapping("/career/request/detail/{id}")
    public String careerRequestDetail(@PathVariable("id") Long id, Model viewModel) {
        viewModel.addAttribute("title", "Dettaglio richiesta");
        viewModel.addAttribute("request", careerRequestService.find(id));
        return "career/requestDetail";
    }

    // Rotta per l'accettazione di una richiesta
    @PostMapping("/career/request/accept/{requestId}")
    public String careerRequestAccept(
            @PathVariable Long requestId,
            RedirectAttributes redirectAttributes) {

        careerRequestService.careerAccept(requestId);
        redirectAttributes.addFlashAttribute(
                "successMessage",
                "Ruolo abilitato per l'utente");

        return "redirect:/admin/dashboard";
    }

    // Rotta per il rifiuto di una richiesta
    @PostMapping("/career/request/reject/{requestId}")
    public String careerRequestReject(
            @PathVariable("requestId") Long requestId,
            RedirectAttributes redirectAttributes) {

        careerRequestService.careerReject(requestId);
        redirectAttributes.addFlashAttribute(
                "errorMessage",
                "Richiesta rifiutata");

        return "redirect:/admin/dashboard";
    }
}