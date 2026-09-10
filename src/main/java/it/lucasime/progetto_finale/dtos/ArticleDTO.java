package it.lucasime.progetto_finale.dtos;

import java.time.LocalDate;

import it.lucasime.progetto_finale.models.Category;
import it.lucasime.progetto_finale.models.Image;
import it.lucasime.progetto_finale.models.User;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@Setter
@NoArgsConstructor
public class ArticleDTO {

    private Long id;
    private String title;
    private String subtitle;
    private String body;
    private LocalDate publishDate;
    private Boolean isAccepted;
    private User user;
    private Category category;
    private Image image;

}
