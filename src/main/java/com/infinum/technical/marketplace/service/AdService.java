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
import com.infinum.technical.marketplace.service.specification.AdSpecification;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.security.core.userdetails.UsernameNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.*;

@Service
public class AdService {
    private final AdRepository adRepository;
    private final CategoryRepository categoryRepository;
    private final UserRepository userRepository;
    private final ImageStorageService imageStorageService;

    private static final int MIN_IMAGES = 1;
    private static final int MAX_IMAGES = 5;

    public AdService(
            AdRepository adRepository,
            CategoryRepository categoryRepository,
            UserRepository userRepository,
            ImageStorageService imageStorageService) {
        this.adRepository = adRepository;
        this.categoryRepository = categoryRepository;
        this.userRepository = userRepository;
        this.imageStorageService = imageStorageService;
    }

    @Transactional
    public AdResponse createAd(AdRequest adRequest, List<MultipartFile> images, UUID userId) {
        List<Image> uploadedImages = Collections.emptyList();
        try {
            User user = userRepository.findById(userId)
                    .orElseThrow(() -> new UsernameNotFoundException("User not found"));


            String contactEmail = (adRequest.contactEmail() == null || adRequest.contactEmail().isBlank())
                    ? user.getEmail()
                    : adRequest.contactEmail();

            String contactPhone = (adRequest.contactPhone() == null || adRequest.contactPhone().isBlank())
                    ? user.getPhoneNumber()
                    : adRequest.contactPhone();

            Category category = categoryRepository.findById(adRequest.categoryId())
                    .orElseThrow(() -> new CategoryNotFoundException("Category not found"));

            if (category.getStatus() != CategoryStatus.ACTIVE) {
                throw new CategoryNotFoundException("Category is not active");
            }

            uploadedImages = imageStorageService.uploadImages(images);

            Advertisement advertisement = new Advertisement(
                    adRequest.title(),
                    adRequest.description(),
                    category,
                    adRequest.condition(),
                    adRequest.price(),
                    contactEmail,
                    contactPhone,
                    uploadedImages,
                    user
            );
            Advertisement savedAd = adRepository.save(advertisement);

            List<ImageResponse> imageResponses = savedAd.getImages().stream()
                    .map(image -> new ImageResponse(
                            image,
                            imageStorageService.generatePublicUrl(image.getS3Key())
                    )).toList();

            return new AdResponse(savedAd, imageResponses);
        } catch (Exception e) {
            if (uploadedImages != null && !uploadedImages.isEmpty()) {
                imageStorageService.deleteImages(uploadedImages);
            }
            throw e;
        }
    }

    @Transactional(readOnly = true)
    public AdResponse getAdById(UUID id) {
        Advertisement advertisement = adRepository.findById(id)
                .orElseThrow(() -> new AdNotFoundException("Advertisement not found"));

        List<ImageResponse> imageResponses = advertisement
                .getImages()
                .stream()
                .map(image ->
                        new ImageResponse(
                                image,
                                imageStorageService.generatePublicUrl(image.getS3Key())
                        )
                ).toList();

        return new AdResponse(advertisement, imageResponses);
    }

    @Transactional(readOnly = true)
    public Page<AdSearchResponse> getAllAds(
            String title,
            UUID categoryId,
            Condition condition,
            BigDecimal minPrice,
            BigDecimal maxPrice,
            Pageable pageable
    ) {
        Specification<Advertisement> spec = AdSpecification.fetchImages()
                .and(AdSpecification.isActive())
                .and(AdSpecification.isNotExpired())
                .and(AdSpecification.hasTitleLike(title))
                .and(AdSpecification.hasCategoryId(categoryId))
                .and(AdSpecification.hasCondition(condition))
                .and(AdSpecification.hasPriceBetween(minPrice, maxPrice));

        Pageable safePageable = sanitizePageable(pageable);

        return adRepository.findAll(spec, safePageable)
                .map(ad -> {
                    List<ImageResponse> imageResponses = ad
                            .getImages()
                            .stream()
                            .map(image ->
                                    new ImageResponse(
                                            image,
                                            imageStorageService.generatePublicUrl(image.getS3Key())
                                    )
                            ).toList();
                    return new AdSearchResponse(ad, imageResponses);
                });
    }

    @Transactional(readOnly = true)
    public Page<AdResponse> getAdsByUserId(UUID userId, AdStatus status, Pageable pageable) {
        Specification<Advertisement> spec = AdSpecification.hasUserId(userId)
                .and(AdSpecification.fetchImages());

        if (status != null) {
            spec = spec.and(AdSpecification.hasStatus(status));
        }

        Pageable safePageable = sanitizePageable(pageable);

        return adRepository.findAll(spec, safePageable)
                .map(ad -> {
                    List<ImageResponse> imageResponses = ad
                            .getImages()
                            .stream()
                            .map(image ->
                                    new ImageResponse(
                                            image,
                                            imageStorageService.generatePublicUrl(image.getS3Key())
                                    )
                            ).toList();
                    return new AdResponse(ad, imageResponses);
                });
    }

    private Pageable sanitizePageable(Pageable pageable) {
        if (pageable.getPageSize() > 100) {
            throw new IllegalArgumentException("Page size exceeds the maximum limit of 100");
        }

        Set<String> allowedSortFields = Set.of("createdAt", "price");

        List<Sort.Order> sanitizedOrders = pageable.getSort().stream()
                .filter(order -> allowedSortFields.contains(order.getProperty()))
                .toList();

        Sort sanitizedSort = sanitizedOrders.isEmpty()
                ? Sort.by(Sort.Order.desc("createdAt"))
                : Sort.by(sanitizedOrders);


        return PageRequest.of(pageable.getPageNumber(), pageable.getPageSize(), sanitizedSort);
    }

    @Transactional
    public AdResponse updateAd(UUID id, AdUpdateRequest adUpdateRequest, List<MultipartFile> newImages, User currentUser) {
        Advertisement ad = adRepository.findByIdWithImages(id)
                .orElseThrow(() -> new AdNotFoundException("Advertisement not found"));

        boolean isOwner = ad.getUser().getId().equals(currentUser.getId());
        boolean isAdmin = currentUser.getRole() == Role.ADMIN || currentUser.getRole() == Role.SUPER_ADMIN;

        if (!isOwner && !isAdmin) {
            throw new SecurityException("You do not have permission to edit this ad");
        }

        if (ad.getAdStatus() == AdStatus.DELETED) {
            throw new ExpiredAdException("Deleted ads cannot be edited");
        }

        if (isAdmin && ad.getAdStatus() != AdStatus.ACTIVE) {
            throw new AdminEditExpiredAdException("Admins cannot edit expired ads");
        }

        boolean adExpired = ad.getAdStatus() == AdStatus.EXPIRED;

        Category category = categoryRepository.findById(adUpdateRequest.categoryId())
                .orElseThrow(() -> new CategoryNotFoundException("Category not found"));

        ad.setTitle(adUpdateRequest.title());
        ad.setDescription(adUpdateRequest.description());
        ad.setCategory(category);
        ad.setCondition(adUpdateRequest.condition());
        ad.setPrice(adUpdateRequest.price());
        ad.setUpdatedAt(LocalDateTime.now());

        if (adExpired) {
            ad.setExpiresAt(LocalDateTime.now().plusDays(30));
            ad.setAdStatus(AdStatus.ACTIVE);
            ad.setNotificationSent(false);
        }

        handleImageUpdates(ad, adUpdateRequest.imagesToDelete(), newImages);

        List<ImageResponse> imageResponses = ad.getImages().stream()
                .map(image -> new ImageResponse(
                        image,
                        imageStorageService.generatePublicUrl(image.getS3Key())
                )).toList();
        return new AdResponse(ad, imageResponses);
    }

    private void handleImageUpdates(
            Advertisement ad,
            List<String> imagesToDelete,
            List<MultipartFile> newImages
    ) {
        int currentImageCount = ad.getImages().size();
        int imagesToDeleteCount = imagesToDelete != null ? imagesToDelete.size() : 0;
        int newImagesCount = newImages != null ? newImages.size() : 0;

        int finalImageCount = currentImageCount - imagesToDeleteCount + newImagesCount;

        if (finalImageCount < MIN_IMAGES) {
            throw new IllegalArgumentException("An advertisement must have at least " + MIN_IMAGES + " image(s)");
        }

        if (finalImageCount > MAX_IMAGES) {
            throw new IllegalArgumentException("An advertisement can have a maximum of " + MAX_IMAGES + " images");
        }

        if (imagesToDelete != null && !imagesToDelete.isEmpty()) {
            Set<String> keysToDelete = new HashSet<>(imagesToDelete);

            List<Image> imagesToDeleteFromStorage = ad
                    .getImages()
                    .stream()
                    .filter(image -> keysToDelete.contains(image.getS3Key()))
                    .toList();

            if (!imagesToDeleteFromStorage.isEmpty()) {
                imageStorageService.deleteImages(imagesToDeleteFromStorage);
            }

            List<Image> remainingImages = ad
                    .getImages()
                    .stream()
                    .filter(image -> !keysToDelete.contains(image.getS3Key()))
                    .toList();

            ad.getImages().clear();
            ad.getImages().addAll(remainingImages);
        }

        if (newImages != null && !newImages.isEmpty()) {
            List<Image> uploadedImages = imageStorageService.uploadImages(newImages);
            ad.getImages().addAll(uploadedImages);
        }
    }
}
