package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.config.SendGridConfigProperties;
import com.sendgrid.Method;
import com.sendgrid.Request;
import com.sendgrid.Response;
import com.sendgrid.SendGrid;
import com.sendgrid.helpers.mail.Mail;
import com.sendgrid.helpers.mail.objects.Content;
import com.sendgrid.helpers.mail.objects.Email;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.Resource;
import org.springframework.core.io.ResourceLoader;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);
    private final SendGrid sendGrid;
    private final String fromEmail;
    private final ResourceLoader resourceLoader;
    private String cachedTemplate;

    public EmailService(SendGrid sendGrid, SendGridConfigProperties config, ResourceLoader resourceLoader) {
        this.sendGrid = sendGrid;
        this.fromEmail = config.getFromEmail();
        this.resourceLoader = resourceLoader;
        this.cachedTemplate = loadEmailTemplate();
    }

    private String loadEmailTemplate() {
        try {
            Resource resource = resourceLoader.getResource("classpath:templates/email-expiration.html");
            return new String(resource.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
        } catch (IOException e) {
            log.error("Error loading email template: {}", e.getMessage());
            return "<p>Your ad has expired</p>";
        }
    }

    public void sendAdExpirationEmail(String toEmail, String adTitle, UUID adId) {
        try {
            Request request = getRequest(toEmail, adTitle);
            Response response = sendGrid.api(request);

            log.info("Email sent with status code: {}", response.getStatusCode());
            log.info("Email response body: {}", response.getBody());
        } catch (IOException e) {
            log.error("Error sending email to {} for ad ID {}: {}", toEmail, adId, e.getMessage());
        }
    }

    private Request getRequest(String toEmail, String adTitle) throws IOException {
        Email from = new Email(fromEmail);
        Email to = new Email(toEmail);
        String subject = "Your ad has expired: " + adTitle;
        String body = cachedTemplate.replace("{{adTitle}}", adTitle);

        Content content = new Content("text/html", body);
        Mail mail = new Mail(from, subject, to, content);

        Request request = new Request();
        request.setMethod(Method.POST);
        request.setEndpoint("mail/send");
        request.setBody(mail.build());
        return request;
    }

}
