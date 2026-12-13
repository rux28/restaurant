package ro.upt.ssd.restaurant.service.impl;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.ObjectProvider;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;
import ro.upt.ssd.restaurant.service.EmailService;

/*
 * Sends plain-text emails over SMTP (Gmail app password or Mailtrap).
 * Spring only creates a JavaMailSender when spring.mail.host is set (e.g. env SPRING_MAIL_HOST);
 * without it, emails are written to the log instead, so the app works without any mail setup.
 */
@Slf4j
@Service
public class EmailServiceImpl implements EmailService {
    private final ObjectProvider<JavaMailSender> mailSender;

    private final String from;

    public EmailServiceImpl(ObjectProvider<JavaMailSender> mailSender,
                            @Value("${app.mail.from:no-reply@bega-bistro.local}") String from) {
        this.mailSender = mailSender;
        this.from = from;
    }

    @Override
    public void send(String to, String subject, String body) {
        JavaMailSender sender = mailSender.getIfAvailable();
        if (sender == null) {
            log.info("Mail is not configured; email not sent.\nTo: {}\nSubject: {}\n{}", to, subject, body);
            return;
        }
        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(from);
            message.setTo(to);
            message.setSubject(subject);
            message.setText(body);
            sender.send(message);
        } catch (Exception e) {
            log.warn("Could not send email '{}' to {}: {}", subject, to, e.getMessage());
        }
    }
}
