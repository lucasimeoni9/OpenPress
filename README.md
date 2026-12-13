# OpenPress

OpenPress è una piattaforma editoriale sviluppata in Java e Spring Boot. Un redattore invia un articolo, un revisore lo valuta e solo gli articoli approvati compaiono sul sito pubblico.

## Il percorso di un articolo

| Chi | Cosa fa | Risultato |
| --- | --- | --- |
| Redattore | Compila il modulo e salva un articolo. | L'articolo è in attesa di revisione. |
| Revisore | Lo apre dalla dashboard e decide se approvarlo o respingerlo. | OpenPress registra l'esito. |
| Visitatore | Consulta la pagina degli articoli o usa la ricerca. | Vede solo gli articoli approvati. |

Il progetto gestisce anche registrazione, accesso, categorie e richieste di cambio ruolo.

## Tecnologie

- **Java 26 e Spring Boot 4.1.1**, come configurato nel [POM](pom.xml).
- **Spring MVC e Thymeleaf** per le pagine; **Spring Security** per l'accesso e i permessi associati ai ruoli.
- **Spring Data JPA, Hibernate e MySQL** per la persistenza.
- **Supabase Storage** per le immagini e **SMTP** per le notifiche email.

La logica editoriale è nel [servizio articoli](src/main/java/it/lucasime/progetto_finale/services/ArticleService.java). I [controller](src/main/java/it/lucasime/progetto_finale/controllers) gestiscono le richieste web, mentre i [template Thymeleaf](src/main/resources/templates) generano le pagine.

## Avvio in locale

1. Installa **JDK 26** e verifica con `java -version` che sia quello selezionato. Avvia un'istanza locale di **MySQL**. Il repository include il Maven Wrapper, che scarica Maven e le dipendenze al primo avvio.
2. Crea un database di prova `progettofinale` nel tuo client MySQL e selezionalo. La configurazione predefinita usa `localhost:3306`. Hibernate non crea le tabelle: esegui, in ordine, [create.sql](.sql/create.sql), [alterTableArticle.sql](.sql/alterTableArticle.sql), [createCareerRequest.sql](.sql/createCareerRequest.sql) e [createImageTable.sql](.sql/createImageTable.sql). Per ruoli e categorie usa le relative istruzioni in [insert.sql](.sql/insert.sql); non importare l'account amministrativo di esempio. Non eseguire `drop.sql`: elimina tabelle.
3. Imposta le variabili d'ambiente nella sessione o nella configurazione di avvio dell'IDE. Usa credenziali di test e non salvarle nel repository.

| Servizio | Variabili richieste dalla configurazione |
| --- | --- |
| MySQL | `DB_USERNAME`, `DB_PASSWORD` |
| Supabase Storage | `PROGETTOFINALE_SUPABASE_URL`, `PROGETTOFINALE_SUPABASE_KEY`, `PROGETTOFINALE_SUPABASE_BUCKET` |
| SMTP | `PROGETTOFINALE_MAIL_HOST`, `PROGETTOFINALE_MAIL_PORT`, `PROGETTOFINALE_MAIL_USERNAME`, `PROGETTOFINALE_MAIL_PASSWORD` |

4. Dalla radice del progetto avvia Spring Boot:

   **Windows (PowerShell)**
   ```powershell
   .\mvnw.cmd spring-boot:run
   ```

   **macOS o Linux**
   ```bash
   bash ./mvnw spring-boot:run
   ```

5. Apri **http://localhost:8080**.

Per provare il flusso editoriale, usa due account di test distinti con i ruoli `ROLE_WRITER` e `ROLE_REVISOR`. Invia un articolo come redattore, approvalo dalla dashboard del revisore e verifica che compaia nella lista pubblica. Il repository contiene anche un test di avvio del contesto Spring (`test` con il Maven Wrapper); richiede un ambiente configurato.
