package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.model.AdStatus;
import com.infinum.technical.marketplace.model.Advertisement;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.repository.AdRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.LocalDateTime;
import java.util.List;

@Component
@EnableScheduling
public class AdExpirationScheduler {

    private final AdRepository adRepository;
    private final EmailService emailService;
    private static final Logger log = LoggerFactory.getLogger(AdExpirationScheduler.class);

    public AdExpirationScheduler(AdRepository adRepository, EmailService emailService) {
        this.adRepository = adRepository;
        this.emailService = emailService;
    }

    @Scheduled(cron = "0 0 7 * * *") // Runs daily at 7 AM
    public void checkAndNotifyExpiredAds() {
        LocalDateTime now = LocalDateTime.now();

        List<Advertisement> expiredAds = adRepository.findAdvertisementByExpiresAtBeforeAndNotificationSentFalse(now);

        for (Advertisement ad : expiredAds) {
            try {
                User user = ad.getUser();
                emailService.sendAdExpirationEmail(
                        user.getEmail(),
                        ad.getTitle(),
                        ad.getId()
                );
                ad.setNotificationSent(true);
                ad.setAdStatus(AdStatus.EXPIRED);
                adRepository.save(ad);
            } catch (Exception e) {
                log.error("Failed to send expiration email for ad ID {}: {}", ad.getId(), e.getMessage());
            }
        }

        log.info("Processed {} expired advertisements", expiredAds.size());
    }
}
