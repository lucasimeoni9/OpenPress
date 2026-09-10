package it.lucasime.progetto_finale.services;

import it.lucasime.progetto_finale.models.CareerRequest;
import it.lucasime.progetto_finale.models.Role;
import it.lucasime.progetto_finale.models.User;
import java.util.List;

public interface CareerRequestService {

    boolean isRoleAlreadyAssigned(User user, CareerRequest careerRequest);

    void save(CareerRequest careerRequest, User user);

    void careerAccept(Long requestId);

    void careerReject(Long requestId);

    CareerRequest find(Long id);

    List<CareerRequest> findPending();

    List<Role> findRequestableRoles();
}