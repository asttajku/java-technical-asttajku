package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.exception.AdNotFoundException;
import com.infinum.technical.marketplace.exception.AdminEditExpiredAdException;
import com.infinum.technical.marketplace.exception.CategoryNotFoundException;
import com.infinum.technical.marketplace.exception.ExpiredAdException;
import com.infinum.technical.marketplace.model.*;
import com.infinum.technical.marketplace.repository.AdRepository;
import com.infinum.technical.marketplace.repository.CategoryRepository;
import com.infinum.technical.marketplace.repository.UserRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.ArgumentMatchers;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.*;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AdServiceTest {
    @Mock
    private AdRepository adRepository;
    @Mock
    private CategoryRepository categoryRepository;
    @Mock
    UserRepository userRepository;
    @Mock
    private ImageStorageService imageStorageService;
    @Mock
    private PasswordEncoder passwordEncoder;
    @InjectMocks
    private AdService adService;

    @Test
    void createAd_ValidArguments_ShouldCreateAdAndReturnAdResponse() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(category.getId());
        List<MultipartFile> files = List.of(mock(MultipartFile.class), mock(MultipartFile.class));
        List<Image> uploadedImages = ImageFixtures.generateTwoImages();

        given(imageStorageService.uploadImages(files)).willReturn(uploadedImages);
        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));
        given(adRepository.save(any(Advertisement.class))).willAnswer(invocation -> {
                    Advertisement ad = invocation.getArgument(0);
                    ad.setId(UUID.randomUUID());
                    return ad;
                }
        );
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.createAd(adRequest, files, user.getId());

        // Then
        assertThat(res).isNotNull();
        assertThat(res.title()).isEqualTo("Brand New iPhone 14");
        assertThat(res.images()).hasSize(2);

        ArgumentCaptor<Advertisement> captor = ArgumentCaptor.forClass(Advertisement.class);
        verify(adRepository).save(captor.capture());
        Advertisement savedAd = captor.getValue();
        assertThat(savedAd.getTitle()).isEqualTo(adRequest.title());
        assertThat(savedAd.getImages()).hasSize(2);
        verify(imageStorageService).uploadImages(files);
        verify(userRepository).findById(user.getId());
        verify(categoryRepository).findById(category.getId());
        verify(adRepository).save(any(Advertisement.class));
    }

    @Test
    void createAd_WithBlankEmail_ShouldUseUserEmail() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        AdRequest adRequest = AdRequestFixtures.generateAdRequestWithBlankEmail(category.getId());
        List<MultipartFile> files = List.of(mock(MultipartFile.class));
        List<Image> uploadedImages = List.of(ImageFixtures.generateJpegImage());

        given(imageStorageService.uploadImages(files)).willReturn(uploadedImages);
        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));
        given(adRepository.save(any(Advertisement.class))).willAnswer(invocation -> {
                    Advertisement ad = invocation.getArgument(0);
                    ad.setId(UUID.randomUUID());
                    return ad;
                }
        );
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.createAd(adRequest, files, user.getId());

        // Then
        assertThat(res).isNotNull();
        assertThat(res.contactInfo().email()).isEqualTo(user.getEmail());

        ArgumentCaptor<Advertisement> captor = ArgumentCaptor.forClass(Advertisement.class);
        verify(adRepository).save(captor.capture());
        Advertisement savedAd = captor.getValue();
        assertThat(savedAd.getContactEmail()).isEqualTo(user.getEmail());
        verify(imageStorageService).uploadImages(files);
        verify(userRepository).findById(user.getId());
        verify(categoryRepository).findById(category.getId());
        verify(adRepository).save(any(Advertisement.class));
    }

    @Test
    void createAd_WithBlankPhone_ShouldUseUserPhone() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        AdRequest adRequest = AdRequestFixtures.generateAdRequestWithBlankPhone(category.getId());
        List<MultipartFile> files = List.of(mock(MultipartFile.class));
        List<Image> uploadedImages = List.of(ImageFixtures.generateJpegImage());

        given(imageStorageService.uploadImages(files)).willReturn(uploadedImages);
        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));
        given(adRepository.save(any(Advertisement.class))).willAnswer(invocation -> {
                    Advertisement ad = invocation.getArgument(0);
                    ad.setId(UUID.randomUUID());
                    return ad;
                }
        );
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.createAd(adRequest, files, user.getId());

        // Then
        assertThat(res).isNotNull();
        assertThat(res.contactInfo().phoneNumber()).isEqualTo(user.getPhoneNumber());

        ArgumentCaptor<Advertisement> captor = ArgumentCaptor.forClass(Advertisement.class);
        verify(adRepository).save(captor.capture());
        Advertisement savedAd = captor.getValue();
        assertThat(savedAd.getContactPhone()).isEqualTo(user.getPhoneNumber());
        verify(imageStorageService).uploadImages(files);
        verify(userRepository).findById(user.getId());
        verify(categoryRepository).findById(category.getId());
    }

    @Test
    void createAd_CategoryNotFound_ThrowsCategoryNotFoundException() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        AdRequest adRequest = AdRequestFixtures.generateValidAdRequest(UUID.randomUUID());
        List<MultipartFile> files = List.of(mock(MultipartFile.class));

        given(userRepository.findById(user.getId())).willReturn(Optional.of(user));
        given(categoryRepository.findById(adRequest.categoryId())).willReturn(Optional.empty());

        // When
        UUID userId = user.getId();
        assertThatThrownBy(() -> adService.createAd(adRequest, files, userId))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessage("Category not found");

        // Then
        verify(userRepository).findById(user.getId());
        verify(categoryRepository).findById(adRequest.categoryId());
        verify(imageStorageService, never()).uploadImages(any());
        verify(imageStorageService, never()).deleteImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void getAllAds_NoFilters_ShouldReturnAllAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category1 = CategoryFixtures.generateCarsCategory();
        List<Image> images = List.of(ImageFixtures.generatePngImage());
        Advertisement ad1 = AdFixtures.generateNewBMWAd(user, category1, images);

        Category category2 = CategoryFixtures.generateElectronicsCategory();
        List<Image> images2 = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category2, images2);

        List<Advertisement> ads = List.of(ad1, ad2);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                null,
                null,
                null,
                null,
                null,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_WithTitleFilter_ShouldReturnFilteredAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<Advertisement> ads = List.of(ad);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                "Used Electronics",
                null,
                null,
                null,
                null,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_WithPriceFilter_ShouldReturnFilteredAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<Advertisement> ads = List.of(ad);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                null,
                null,
                null,
                new java.math.BigDecimal("500.00"),
                new java.math.BigDecimal("1000.00"),
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_WithNoMatchingAds_ShouldReturnEmptyPage() {
        // Given
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(List.of(), pageable, 0);

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                "NonExistentTitle",
                null,
                null,
                null,
                null,
                pageable);

        // Then
        assertThat(result.getContent()).isEmpty();
        assertThat(result.getTotalElements()).isZero();
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_FilterByCategory_ShouldReturnFilteredAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<Advertisement> ads = List.of(ad);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                null,
                category.getId(),
                null,
                null,
                null,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_FilterByCondition_ShouldReturnFilteredAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<Advertisement> ads = List.of(ad);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                null,
                null,
                Condition.USED,
                null,
                null,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_CombinedFilters_ShouldReturnMatchingAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        List<Advertisement> ads = List.of(ad);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                "Used Laptop",
                category.getId(),
                Condition.USED,
                new java.math.BigDecimal("700.00"),
                new java.math.BigDecimal("800.00"),
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_WithSortByPrice_ShouldSortCorrectly() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad1 = AdFixtures.generateUsedElectronicsAd(user, category, images);
        ad1.setPrice(new java.math.BigDecimal("800.00"));
        Advertisement ad2 = AdFixtures.generateUsedElectronicsAd(user, category, images);
        ad2.setPrice(new java.math.BigDecimal("600.00"));

        List<Advertisement> ads = List.of(ad2, ad1);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("price").ascending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());
        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdSearchResponse> result = adService.getAllAds(
                null,
                null,
                null,
                null,
                null,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getContent().getFirst().price()).isEqualByComparingTo(new BigDecimal("600.00"));
        assertThat(result.getContent().getLast().price()).isEqualByComparingTo(new BigDecimal("800.00"));
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAllAds_WithInvalidPageSize_ShouldThrowException() {
        // Given
        Pageable pageable = PageRequest.of(0, 101, Sort.by("createdAt").descending());

        // When / Then
        assertThatThrownBy(() -> adService.getAllAds(
                null,
                null,
                null,
                null,
                null,
                pageable))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("Page size exceeds the maximum limit of 100");
    }

    @Test
    void getAdById_WithExistingAdId_ShouldReturnAdResponse() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement ad = AdFixtures.generateUsedElectronicsAd(user, category, images);

        given(adRepository.findById(ad.getId())).willReturn(Optional.of(ad));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.getAdById(ad.getId());

        // Then
        assertThat(res).isNotNull();
        assertThat(res.title()).isEqualTo(ad.getTitle());
        assertThat(res.images()).hasSize(2);

        verify(adRepository).findById(ad.getId());
    }

    @Test
    void getAdById_NonExistingAdId_ShouldThrowException() {
        // Given
        UUID nonExistingAdId = UUID.randomUUID();
        given(adRepository.findById(nonExistingAdId)).willReturn(Optional.empty());

        // When / Then
        assertThatThrownBy(() -> adService.getAdById(nonExistingAdId))
                .isInstanceOf(com.infinum.technical.marketplace.exception.AdNotFoundException.class)
                .hasMessage("Advertisement not found");

        verify(adRepository).findById(nonExistingAdId);
    }

    @Test
    void getAdsByUserId_NoStatusFilter_ShouldReturnAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad1 = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement ad2 = AdFixtures.generateNewBMWAd(user, category, images);
        ad2.setAdStatus(AdStatus.EXPIRED);

        List<Advertisement> ads = List.of(ad1, ad2);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdResponse> result = adService.getAdsByUserId(
                user.getId(),
                null,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(2);
        assertThat(result.getTotalElements()).isEqualTo(2);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void getAdsByUserId_WithStatusFilter_ShouldReturnFilteredAds() {
        // Given
        User user = UserFixtures.generateUser123(passwordEncoder);
        Category category = CategoryFixtures.generateElectronicsCategory();
        List<Image> images = List.of(ImageFixtures.generateJpegImage());
        Advertisement ad1 = AdFixtures.generateUsedElectronicsAd(user, category, images);
        Advertisement ad2 = AdFixtures.generateNewBMWAd(user, category, images);
        ad2.setAdStatus(AdStatus.EXPIRED);

        List<Advertisement> ads = List.of(ad1);
        Pageable pageable = PageRequest.of(0, 20, Sort.by("createdAt").descending());
        Page<Advertisement> adPage = new PageImpl<>(ads, pageable, ads.size());

        given(adRepository.findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class)))
                .willReturn(adPage);
        given(imageStorageService.generatePublicUrl(any()))
                .willReturn("https://example.com/image.jpeg");

        // When
        Page<AdResponse> result = adService.getAdsByUserId(
                user.getId(),
                AdStatus.ACTIVE,
                pageable);

        // Then
        assertThat(result.getContent()).hasSize(1);
        assertThat(result.getTotalElements()).isEqualTo(1);
        verify(adRepository).findAll(ArgumentMatchers.<Specification<Advertisement>>any(), any(Pageable.class));
    }

    @Test
    void updateAd_OwnerUpdatesActiveAd_ShouldUpdateSuccessfully() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category oldCategory = CategoryFixtures.generateElectronicsCategory();
        Category newCategory = CategoryFixtures.generateCarsCategory();

        List<Image> oldImages = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, oldCategory, oldImages);

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(newCategory.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(newCategory.getId())).willReturn(Optional.of(newCategory));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.updateAd(existingAd.getId(), request, List.of(), owner);

        // Then
        assertThat(res).isNotNull();
        assertThat(res.title()).isEqualTo(request.title());
        assertThat(res.category()).isEqualTo(newCategory.getName());
    }

    @Test
    void updateAd_NonOwnerUpdatesAd_ShouldThrowException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        User nonOwner = UserFixtures.generateUser321(passwordEncoder);
        nonOwner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, images);
        UUID existingAdId = existingAd.getId();

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));

        List<MultipartFile> emptyImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, emptyImages, nonOwner))
                .isInstanceOf(SecurityException.class)
                .hasMessage("You do not have permission to edit this ad");

        verify(adRepository).findByIdWithImages(existingAd.getId());
        verify(categoryRepository, never()).findById(any());
        verify(imageStorageService, never()).deleteImages(any());
        verify(imageStorageService, never()).uploadImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void updateAd_OwnerUpdatesExpiredAd_ShouldRepublishWithNewExpiration() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category oldCategory = CategoryFixtures.generateElectronicsCategory();
        Category newCategory = CategoryFixtures.generateCarsCategory();

        List<Image> oldImages = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, oldCategory, oldImages);
        existingAd.setAdStatus(AdStatus.EXPIRED);
        existingAd.setExpiresAt(LocalDateTime.now().minusDays(1));

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(newCategory.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(newCategory.getId())).willReturn(Optional.of(newCategory));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.updateAd(existingAd.getId(), request, List.of(), owner);

        // Then
        assertThat(res).isNotNull();
        assertThat(existingAd.getAdStatus()).isEqualTo(AdStatus.ACTIVE);
        assertThat(res.category()).isEqualTo(newCategory.getName());
        assertThat(existingAd.getExpiresAt()).isAfter(LocalDateTime.now().plusDays(29));

        verify(adRepository).findByIdWithImages(existingAd.getId());
    }

    @Test
    void updateAd_AdminUpdatesActiveAd_ShouldUpdateSuccessfully() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        User admin = UserFixtures.generateAdminUser(passwordEncoder);
        admin.setId(UUID.randomUUID());

        Category oldCategory = CategoryFixtures.generateElectronicsCategory();
        Category newCategory = CategoryFixtures.generateCarsCategory();

        List<Image> oldImages = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, oldCategory, oldImages);

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(newCategory.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(newCategory.getId())).willReturn(Optional.of(newCategory));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.updateAd(existingAd.getId(), request, List.of(), admin);

        // Then
        assertThat(res).isNotNull();
        assertThat(res.title()).isEqualTo(request.title());
        assertThat(res.category()).isEqualTo(newCategory.getName());
    }

    @Test
    void updateAd_AdminTriesToUpdateExpiredAd_ShouldThrowExpiredAdException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        User admin = UserFixtures.generateAdminUser(passwordEncoder);
        admin.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, images);
        UUID existingAdId = existingAd.getId();
        existingAd.setAdStatus(AdStatus.EXPIRED);
        existingAd.setExpiresAt(LocalDateTime.now().minusDays(1));

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));

        List<MultipartFile> emptyImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, emptyImages, admin))
                .isInstanceOf(AdminEditExpiredAdException.class)
                .hasMessage("Admins cannot edit expired ads");

        verify(adRepository).findByIdWithImages(existingAd.getId());
        verify(categoryRepository, never()).findById(any());
        verify(imageStorageService, never()).deleteImages(any());
        verify(imageStorageService, never()).uploadImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void updateAd_NonOwnerNonAdmin_ShouldThrowSecurityException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        User nonOwner = UserFixtures.generateUser321(passwordEncoder);
        nonOwner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, images);
        UUID existingAdId = existingAd.getId();

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));

        List<MultipartFile> emptyImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, emptyImages, nonOwner))
                .isInstanceOf(SecurityException.class)
                .hasMessage("You do not have permission to edit this ad");

        verify(adRepository).findByIdWithImages(existingAd.getId());
        verify(categoryRepository, never()).findById(any());
        verify(imageStorageService, never()).deleteImages(any());
        verify(imageStorageService, never()).uploadImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void updateAd_DeletedAd_ShouldThrowExpiredAdException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> images = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, images);
        UUID existingAdId = existingAd.getId();
        existingAd.setAdStatus(AdStatus.DELETED);

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));

        List<MultipartFile> emptyImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, emptyImages, owner))
                .isInstanceOf(ExpiredAdException.class)
                .hasMessage("Deleted ads cannot be edited");

        verify(adRepository).findByIdWithImages(existingAd.getId());
        verify(categoryRepository, never()).findById(any());
        verify(imageStorageService, never()).deleteImages(any());
        verify(imageStorageService, never()).uploadImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void updateAd_NonExistentAd_ShouldThrowAdNotFoundException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        UUID nonExistentAdId = UUID.randomUUID();

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(UUID.randomUUID());

        given(adRepository.findByIdWithImages(nonExistentAdId)).willReturn(Optional.empty());

        List<MultipartFile> emptyImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(nonExistentAdId, request, emptyImages, owner))
                .isInstanceOf(AdNotFoundException.class)
                .hasMessage("Advertisement not found");

        verify(adRepository).findByIdWithImages(nonExistentAdId);
        verify(categoryRepository, never()).findById(any());
        verify(imageStorageService, never()).deleteImages(any());
        verify(imageStorageService, never()).uploadImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void updateAd_CategoryNotFound_ShouldThrowCategoryNotFoundException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category oldCategory = CategoryFixtures.generateElectronicsCategory();

        List<Image> oldImages = ImageFixtures.generateTwoImages();
        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, oldCategory, oldImages);
        UUID existingAdId = existingAd.getId();

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(UUID.randomUUID());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(request.categoryId())).willReturn(Optional.empty());

        List<MultipartFile> emptyImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, emptyImages, owner))
                .isInstanceOf(CategoryNotFoundException.class)
                .hasMessage("Category not found");

        verify(adRepository).findByIdWithImages(existingAd.getId());
        verify(categoryRepository).findById(request.categoryId());
        verify(imageStorageService, never()).deleteImages(any());
        verify(imageStorageService, never()).uploadImages(any());
        verify(adRepository, never()).save(any(Advertisement.class));
    }

    @Test
    void updateAd_WithNewImages_ShouldAddImages() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        List<Image> oldImages = new ArrayList<>(List.of(ImageFixtures.generateJpegImage()));

        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, oldImages);

        List<MultipartFile> newImages = List.of(mock(MultipartFile.class), mock(MultipartFile.class));
        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));
        given(imageStorageService.uploadImages(newImages))
                .willReturn(List.of(ImageFixtures.generatePngImage(), ImageFixtures.generateJpegImage()));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.updateAd(existingAd.getId(), request, newImages, owner);

        // Then
        assertThat(res).isNotNull();
        assertThat(res.images()).hasSize(3); // 1 old + 2 new
    }

    @Test
    void updateAd_DeleteImages_ShouldRemoveImagesFromStorageAndEntity() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        Image image1 = ImageFixtures.generateJpegImage();
        Image image2 = ImageFixtures.generatePngImage();
        List<Image> oldImages = new ArrayList<>(List.of(image1, image2));

        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, oldImages);

        AdUpdateRequest request = AdUpdateRequestFixtures
                .generateAdUpdateRequestWithImagesToDelete(
                        category.getId(),
                        image1.getS3Key()
                );

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.updateAd(existingAd.getId(), request, List.of(), owner);

        // Then
        assertThat(res).isNotNull();
        assertThat(res.images()).hasSize(1); // 2 old - 1 deleted

        verify(imageStorageService).deleteImages(List.of(image1));
    }

    @Test
    void updateAd_DeleteAndAddImages_ShouldHandleBothOperations() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        Image image1 = ImageFixtures.generateJpegImage();
        Image image2 = ImageFixtures.generatePngImage();
        List<Image> oldImages = new ArrayList<>(List.of(image1, image2));

        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, oldImages);

        List<MultipartFile> newImages = List.of(mock(MultipartFile.class));
        AdUpdateRequest request = AdUpdateRequestFixtures
                .generateAdUpdateRequestWithImagesToDelete(
                        category.getId(),
                        image1.getS3Key()
                );

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));
        given(imageStorageService.uploadImages(newImages))
                .willReturn(List.of(ImageFixtures.generatePngImage()));
        given(imageStorageService.generatePublicUrl(any())).willReturn("https://example.com/image.jpeg");

        // When
        AdResponse res = adService.updateAd(existingAd.getId(), request, newImages, owner);

        // Then
        assertThat(res).isNotNull();
        assertThat(res.images()).hasSize(2); // 2 old - 1 deleted + 1 new

        verify(imageStorageService).deleteImages(List.of(image1));
    }

    @Test
    void updateAd_TryToDeleteAllImages_ShouldThrowException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        Image image1 = ImageFixtures.generateJpegImage();
        List<Image> oldImages = new ArrayList<>(List.of(image1));

        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, oldImages);
        UUID existingAdId = existingAd.getId();

        AdUpdateRequest request = AdUpdateRequestFixtures
                .generateAdUpdateRequestWithImagesToDelete(
                        category.getId(),
                        image1.getS3Key()
                );

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));

        List<MultipartFile> emptyNewImages = List.of();

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, emptyNewImages, owner))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("An advertisement must have at least 1 image(s)");

        verify(imageStorageService, never()).deleteImages(any());
    }

    @Test
    void updateAd_ExceedMaxImages_ShouldThrowException() {
        // Given
        User owner = UserFixtures.generateUser123(passwordEncoder);
        owner.setId(UUID.randomUUID());

        Category category = CategoryFixtures.generateElectronicsCategory();

        Image image1 = ImageFixtures.generateJpegImage();
        Image image2 = ImageFixtures.generatePngImage();
        List<Image> oldImages = new ArrayList<>(List.of(image1, image2));

        Advertisement existingAd = AdFixtures.generateUsedElectronicsAd(owner, category, oldImages);
        UUID existingAdId = existingAd.getId();

        List<MultipartFile> newImages = List.of(
                mock(MultipartFile.class),
                mock(MultipartFile.class),
                mock(MultipartFile.class),
                mock(MultipartFile.class)
        ); // 4 new images

        AdUpdateRequest request = AdUpdateRequestFixtures.generateValidAdUpdateRequest(category.getId());

        given(adRepository.findByIdWithImages(existingAd.getId())).willReturn(Optional.of(existingAd));
        given(categoryRepository.findById(category.getId())).willReturn(Optional.of(category));

        // When / Then
        assertThatThrownBy(() -> adService.updateAd(existingAdId, request, newImages, owner))
                .isInstanceOf(IllegalArgumentException.class)
                .hasMessage("An advertisement can have a maximum of 5 images");

        verify(imageStorageService, never()).uploadImages(any());
    }
}
