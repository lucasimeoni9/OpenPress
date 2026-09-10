package it.lucasime.progetto_finale.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Setter
@Getter
@NoArgsConstructor
@Entity
@Table(name = "career_request")
public class CareerRequest {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @NotBlank(message = "La motivazione è obbligatoria")
    @Size(max = 1000, message = "La motivazione può contenere al massimo 1000 caratteri")
    @Column(nullable = false, length = 1000)
    private String body;

    @Column(nullable = false)
    private Boolean isChecked = false;

    @ManyToOne
    @JoinColumn(name = "user_id", nullable = false)
    private User user;

    @NotNull(message = "Devi scegliere un ruolo")
    @ManyToOne
    @JoinColumn(name = "role_id", nullable = false)
    private Role role;
}