package it.lucasime.progetto_finale.services;

import java.util.List;
import java.util.Set;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import it.lucasime.progetto_finale.models.CareerRequest;
import it.lucasime.progetto_finale.models.Role;
import it.lucasime.progetto_finale.models.User;
import it.lucasime.progetto_finale.repositories.CareerRequestRepository;
import it.lucasime.progetto_finale.repositories.RoleRepository;
import it.lucasime.progetto_finale.repositories.UserRepository;

@Service
public class CareerRequestServiceImpl implements CareerRequestService {

    @Autowired
    private CareerRequestRepository careerRequestRepository;

    @Autowired
    private EmailService emailService;

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Override
    @Transactional(readOnly = true)
    // controlla se l'utente possiede già il ruolo o ha una richiesta ancora
    // pendente
    public boolean isRoleAlreadyAssigned(User user, CareerRequest careerRequest) {
        // verifica che il ruolo ricevuto possa realmente essere richiesto
        Role requestedRole = validateRequestableRole(careerRequest.getRole());

        boolean alreadyOwned = user.getRoles().stream()
                .anyMatch(role -> role.getId().equals(requestedRole.getId()));

        boolean alreadyPending = careerRequestRepository
                .existsByUserIdAndRoleIdAndIsCheckedFalse(
                        user.getId(),
                        requestedRole.getId());

        return alreadyOwned || alreadyPending;
    }

    @Override
    @Transactional
    // salva una richiesta di ruolo associandola all'utente autenticato
    public void save(CareerRequest careerRequest, User user) {
        // completa la richiesta associando utente, ruolo validato e stato iniziale
        Role requestedRole = validateRequestableRole(careerRequest.getRole());

        careerRequest.setUser(user);
        careerRequest.setRole(requestedRole);
        careerRequest.setIsChecked(false);
        careerRequestRepository.save(careerRequest);

        // Invio email di richiesta del ruolo all'admin
        emailService.sendSimpleEmail(
                "adminAulabpost@admin.com",
                "Richiesta per ruolo: " + careerRequest.getRole().getName(),
                "C'è una nuova richiesta di collaborazione da parte di " + user.getUsername());
    }

    @Override
    @Transactional
    public void careerAccept(Long requestId) {
        CareerRequest request = findPendingRequest(requestId);

        User user = request.getUser();
        Role role = request.getRole();

        List<Role> rolesUser = user.getRoles();
        Role newRole = roleRepository.findByName(role.getName());

        // evita di inserire due volte lo stesso ruolo nell'elenco dell'utente
        boolean roleAlreadyPresent = rolesUser.stream()
                .anyMatch(existingRole -> existingRole.getId().equals(newRole.getId()));

        if (!roleAlreadyPresent) {
            rolesUser.add(newRole);
        }

        user.setRoles(rolesUser);
        userRepository.save(user);

        // marca la richiesta come gestita
        request.setIsChecked(true);
        careerRequestRepository.save(request);

        // comunica all'utente che la richiesta è stata accettata
        emailService.sendSimpleEmail(
                user.getEmail(),
                "Ruolo abilitato",
                "Ciao, la tua richiesta di collaborazione è stata accettata dalla nostra amministrazione");
    }

    @Override
    @Transactional
    // rifiuta la richiesta e la marca come già gestita
    public void careerReject(Long requestId) {
        CareerRequest request = findPendingRequest(requestId);
        request.setIsChecked(true);
        careerRequestRepository.save(request);

        // comunica all'utente che la richiesta non è stata accettata
        emailService.sendSimpleEmail(
                request.getUser().getEmail(),
                "Richiesta di collaborazione",
                "Ciao, la tua richiesta di collaborazione non è stata accettata");
    }

    @Override
    @Transactional(readOnly = true)
    public CareerRequest find(Long id) {
        return careerRequestRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.NOT_FOUND,
                        "Richiesta con id " + id + " non trovata"));
    }

    @Override
    @Transactional(readOnly = true)
    // recupera tutte le richieste che devono ancora essere gestite
    public List<CareerRequest> findPending() {
        return careerRequestRepository.findByIsCheckedFalse();
    }

    @Override
    @Transactional(readOnly = true)
    // restituisce solamente i ruoli che un normale utente può richiedere
    public List<Role> findRequestableRoles() {
        return roleRepository.findAll().stream()
                .filter(role -> Set.of("ROLE_WRITER", "ROLE_REVISOR")
                        .contains(role.getName()))
                .toList();
    }

    // recupera una richiesta verificando che non sia già stata gestita
    private CareerRequest findPendingRequest(Long requestId) {
        CareerRequest request = find(requestId);

        if (Boolean.TRUE.equals(request.getIsChecked())) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Questa richiesta è già stata gestita");
        }

        return request;
    }

    // valida il ruolo ricevuto impedendo la richiesta di ruoli non consentiti
    private Role validateRequestableRole(Role submittedRole) {
        if (submittedRole == null || submittedRole.getId() == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Ruolo non valido");
        }

        // ricarica il ruolo dal database senza fidarsi direttamente dei dati inviati
        // dal form
        Role role = roleRepository.findById(submittedRole.getId())
                .orElseThrow(() -> new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "Ruolo non valido"));

        if (!Set.of("ROLE_WRITER", "ROLE_REVISOR").contains(role.getName())) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Questo ruolo non può essere richiesto");
        }

        return role;
    }
}