package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.model.*;
import com.infinum.technical.marketplace.repository.AdRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.security.crypto.password.PasswordEncoder;

import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdExpirationSchedulerTest {

    @Mock
    private AdRepository adRepository;
    @Mock
    private EmailService emailService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private AdExpirationScheduler scheduler;

    @Test
    void checkAndNotifyExpiredAds_shouldProcessExpiredAds() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateCarsCategory();
        List<Image> uploadedImages = ImageFixtures.generateTwoImages();

        Advertisement expiredAd1 = AdFixtures.generateNewBMWAd(owner, category, uploadedImages);
        expiredAd1.setExpiresAt(LocalDateTime.now().minusDays(1));
        List<Advertisement> expiredAds = List.of(expiredAd1);

        given(adRepository.findAdvertisementByExpiresAtBeforeAndNotificationSentFalse(any(LocalDateTime.class)))
                .willReturn(expiredAds);

        // When
        scheduler.checkAndNotifyExpiredAds();

        // Then
        verify(emailService).sendAdExpirationEmail(
                expiredAd1.getUser().getEmail(),
                expiredAd1.getTitle(),
                expiredAd1.getId()
        );

        ArgumentCaptor<Advertisement> captor = ArgumentCaptor.forClass(Advertisement.class);
        verify(adRepository).save(captor.capture());
        Advertisement savedAd = captor.getValue();
        assertThat(savedAd.isNotificationSent()).isTrue();
        assertThat(savedAd.getAdStatus()).isEqualTo(AdStatus.EXPIRED);
    }

    @Test
    void checkAndNotifyExpiredAds_shouldHandleNoExpiredAds() {
        // Given
        given(adRepository.findAdvertisementByExpiresAtBeforeAndNotificationSentFalse(any(LocalDateTime.class)))
                .willReturn(Collections.emptyList());

        // When
        scheduler.checkAndNotifyExpiredAds();

        // Then
        verify(emailService, never()).sendAdExpirationEmail(anyString(), anyString(), any(UUID.class));
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void checkAndNotifyExpiredAds_shouldHandleEmailSendingFailure() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateCarsCategory();
        List<Image> uploadedImages = ImageFixtures.generateTwoImages();

        Advertisement expiredAd1 = AdFixtures.generateNewBMWAd(owner, category, uploadedImages);
        expiredAd1.setExpiresAt(LocalDateTime.now().minusDays(1));
        List<Advertisement> expiredAds = List.of(expiredAd1);

        given(adRepository.findAdvertisementByExpiresAtBeforeAndNotificationSentFalse(any(LocalDateTime.class)))
                .willReturn(expiredAds);

        doThrow(new RuntimeException("Email service failure"))
                .when(emailService).sendAdExpirationEmail(
                        expiredAd1.getContactEmail(),
                        expiredAd1.getTitle(),
                        expiredAd1.getId()
                );

        // When
        scheduler.checkAndNotifyExpiredAds();

        // Then
        verify(emailService, never()).sendAdExpirationEmail(anyString(), anyString(), any(UUID.class));
        verify(adRepository, never()).save(any(Advertisement.class));
    }
}
