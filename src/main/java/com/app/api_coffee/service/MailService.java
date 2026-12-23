package com.app.api_coffee.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Async;
import org.springframework.stereotype.Service;

@Slf4j
@Service
@RequiredArgsConstructor
public class MailService {

    private final ObjectProvider<JavaMailSender> mailSender;

    @Value("${app.mail.enabled:false}")
    private boolean enabled;

    @Value("${app.mail.from:nao-responda@localhost}")
    private String from;

    @Async // Não faz o pedido esperar o envio
    public void sendPasswordReset(String to, String link) {
        if(!enabled) {
            log.info("[DEV] Link de redefinição de senha para {}: {}", to, link);
            return;
        }

        JavaMailSender sender = mailSender.getIfAvailable();
        if(sender == null) {
            log.error("Envio do e-mail ativado, mas o SMTP não está configurado");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject("Redefinição de senha - My Coffee Diary");
            message.setText("Você pediu para dedefinir a senha.\n\n"
                        + "Acesse o link abaixo (Válido por 30 minutos):\n" + link + "\n\n"
                        + "Se não foi você, ignore este e-mail: sua senha continua a mesma.");
            sender.send(message);
        }catch (Exception e) {
            log.error("Falha ao enviar e-mail de redefinição de senha", e);
        }
    }

}
