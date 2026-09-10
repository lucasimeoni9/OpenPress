package it.lucasime.progetto_finale.services;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Service
public class EmailServiceImpl implements EmailService {

    @Autowired
    private JavaMailSender mailSender;

    // invia una email semplice in modo asincrono
    @Async
    public void sendSimpleEmail(String to, String subject, String text) {
        // prepara mittente, destinatario, oggetto e contenuto del messaggio
        SimpleMailMessage message = new SimpleMailMessage();
        message.setFrom("aulabpost@administration.com");
        message.setTo(to);
        message.setSubject(subject);
        message.setText(text);
        mailSender.send(message);
    }
}