package it.lucasime.progetto_finale.services;

import java.util.List;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

import it.lucasime.progetto_finale.dtos.UserDTO;
import it.lucasime.progetto_finale.models.Role;
import it.lucasime.progetto_finale.models.User;
import it.lucasime.progetto_finale.repositories.RoleRepository;
import it.lucasime.progetto_finale.repositories.UserRepository;

@Service
public class UserServiceImpl implements UserService {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private RoleRepository roleRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Override
    // recupera un utente tramite email
    public User findUserByEmail(String email) {
        return userRepository.findByEmail(email);
    }

    @Override
    public User find(Long id) {
        return userRepository.findById(id).get();
    }

    @Override
    // crea un nuovo utente partendo dai dati ricevuti nel DTO
    public void saveUser(UserDTO userDTO) {

        User user = new User();

        // costruisce lo username utilizzando nome e cognome
        user.setUsername(userDTO.getFirstName() + " " + userDTO.getLastName());

        user.setEmail(userDTO.getEmail());

        // salva la password solamente dopo averla codificata
        user.setPassword(passwordEncoder.encode(userDTO.getPassword()));

        // assegna automaticamente il ruolo base a ogni nuovo utente
        Role role = roleRepository.findByName("ROLE_USER");
        user.setRoles(List.of(role));
        userRepository.save(user);
    }
}