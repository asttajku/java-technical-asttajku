package com.infinum.technical.marketplace.config;

import com.sendgrid.SendGrid;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class SendGridConfig {

    private String apiKey;

    public SendGridConfig(SendGridConfigProperties config) {
        this.apiKey = config.getApiKey();
    }

    @Bean
    public SendGrid sendGrid() {
        return new SendGrid(apiKey);
    }
}
