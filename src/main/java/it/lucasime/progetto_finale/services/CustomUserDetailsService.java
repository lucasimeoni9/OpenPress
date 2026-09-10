package it.lucasime.progetto_finale.services;

import java.util.Arrays;
import java.util.Collection;
import java.util.stream.Collectors;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.core.GrantedAuthority;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.userdetails.UserDetailsService;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;

import it.lucasime.progetto_finale.models.Role;
import it.lucasime.progetto_finale.models.User;
import it.lucasime.progetto_finale.repositories.UserRepository;

@Service
public class CustomUserDetailsService implements UserDetailsService {

    @Autowired
    private UserRepository userRepository;

    @Override
    // carica dal database l'utente utilizzato da Spring Security durante il login
    public CustomUserDetails loadUserByUsername(String username)
            throws UsernameNotFoundException {

        // nel progetto l'email viene utilizzata come username di autenticazione
        User user = userRepository.findByEmail(username);

        if (user == null) {
            throw new UsernameNotFoundException(
                    "Invalid credentials");
        }

        // converte l'utente dell'applicazione nel formato richiesto da Spring Security
        return new CustomUserDetails(
                user.getId(),
                user.getUsername(),
                user.getEmail(),
                user.getPassword(),
                mapRolesToAuthorities(user.getRoles()));
    }

    // converte i ruoli applicativi nelle authority utilizzate da Spring Security
    private Collection<? extends GrantedAuthority> mapRolesToAuthorities(
            Collection<Role> roles) {

        Collection<? extends GrantedAuthority> mapRoles = null;

        if (roles.size() != 0) {
            mapRoles = roles.stream()
                    .map(role -> new SimpleGrantedAuthority(
                            role.getName()))
                    .collect(Collectors.toList());
            // se l'utente non possiede ruoli viene assegnata l'authority base ROLE_USER
        } else {
            mapRoles = Arrays.asList(
                    new SimpleGrantedAuthority("ROLE_USER"));
        }

        return mapRoles;
    }
}