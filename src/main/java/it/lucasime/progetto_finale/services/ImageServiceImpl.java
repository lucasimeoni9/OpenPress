package it.lucasime.progetto_finale.services;

import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.util.MultiValueMap;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

import it.lucasime.progetto_finale.models.Article;
import it.lucasime.progetto_finale.models.Image;
import it.lucasime.progetto_finale.repositories.ImageRepository;
import it.lucasime.progetto_finale.utils.StringManipulation;

import org.springframework.http.*;

import jakarta.transaction.Transactional;

@Service
public class ImageServiceImpl implements ImageService {

    @Autowired
    private ImageRepository imageRepository;

    @Value("${supabase.url}")
    private String supabaseUrl;

    @Value("${supabase.key}")
    private String supabaseKey;

    @Value("${supabase.bucket}")
    private String supabaseBucket;

    @Value("${supabase.image}")
    private String supabaseImage;

    private final RestTemplate restTemplate = new RestTemplate();

    // salva nel database l'URL pubblico dell'immagine associata all'articolo
    public void saveImageOnDB(String url, Article article) {
        // converte l'URL di upload nell'URL pubblico utilizzabile nelle pagine
        url = url.replace(supabaseBucket, supabaseImage);
        imageRepository.save(Image.builder().path(url).article(article).build());
    }

    // carica in modo asincrono l'immagine nel bucket Supabase
    @Async
    public CompletableFuture<String> saveImageOnCloud(MultipartFile file) throws Exception {
        if (!file.isEmpty()) {
            try {
                // genera un nome univoco per evitare collisioni tra file con lo stesso nome
                String nameFile = UUID.randomUUID().toString() + "_" + file.getOriginalFilename();

                String extension = StringManipulation.getFileExtension(nameFile);

                String url = supabaseUrl + supabaseBucket + nameFile;

                MultiValueMap<String, Object> body = new LinkedMultiValueMap<>();

                body.add("file", file.getBytes());

                // prepara gli header necessari per autenticare la richiesta verso Supabase
                HttpHeaders headers = new HttpHeaders();
                headers.set("Content-Type", "image/" + extension);
                headers.set("Authorization", "Bearer " + supabaseKey);

                HttpEntity<byte[]> requestEntity = new HttpEntity<>(file.getBytes(), headers);

                // invia il file al servizio di storage tramite richiesta HTTP
                restTemplate.exchange(url, HttpMethod.POST, requestEntity, String.class);

                return CompletableFuture.completedFuture(url);

            } catch (Exception e) {
                e.printStackTrace();
            }
        } else {
            throw new IllegalArgumentException("File is empty");
        }

        return CompletableFuture.failedFuture(null);
    }

    // elimina l'immagine sia dal database sia dallo storage Supabase
    @Transactional
    public void deleteImage(String imagePath) throws IOException {
        String url = imagePath.replace(supabaseImage, supabaseBucket);

        // elimina prima il riferimento all'immagine memorizzato nel database
        imageRepository.deleteByPath(imagePath);

        RestTemplate restTemplate = new RestTemplate();

        HttpHeaders headers = new HttpHeaders();
        headers.set("Authorization", "Bearer " + supabaseKey);

        HttpEntity<String> entity = new HttpEntity<>(headers);

        // invia la richiesta HTTP di cancellazione del file allo storage
        ResponseEntity<String> response = restTemplate.exchange(url, HttpMethod.DELETE, entity, String.class);

        System.out.println(response.getBody());
    }
}