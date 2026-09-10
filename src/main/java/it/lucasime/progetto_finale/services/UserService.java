package it.lucasime.progetto_finale.services;

import it.lucasime.progetto_finale.dtos.UserDTO;
import it.lucasime.progetto_finale.models.User;

public interface UserService {

    void saveUser(UserDTO userDTO);

    User findUserByEmail(String email);

    User find(Long id);
}