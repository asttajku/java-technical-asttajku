package com.infinum.technical.marketplace.controller;

import com.infinum.technical.marketplace.controller.dto.*;
import com.infinum.technical.marketplace.model.Condition;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.service.AdService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/ads")
public class AdController {
    private final AdService adService;

    public AdController(AdService adService) {
        this.adService = adService;
    }

    @PostMapping
    public ResponseEntity<AdResponse> createAd(
            @Valid @RequestPart("request") AdRequest adRequest,
            @RequestPart(value = "images") List<MultipartFile> images,
            @AuthenticationPrincipal User currentUser
    ) {
        UUID userId = currentUser.getId();
        AdResponse createdAd = adService.createAd(adRequest, images, userId);
        return ResponseEntity.status(HttpStatus.CREATED).body(createdAd);
    }

    @GetMapping("/{id}")
    public ResponseEntity<AdResponse> getAdById(@PathVariable UUID id) {
        AdResponse adResponse = adService.getAdById(id);
        return ResponseEntity.ok(adResponse);
    }

    @GetMapping
    public ResponseEntity<PageResponse<AdSearchResponse>> getAllAds(
            @RequestParam(required = false) String title,
            @RequestParam(required = false) UUID categoryId,
            @RequestParam(required = false) Condition condition,
            @RequestParam(required = false) BigDecimal minPrice,
            @RequestParam(required = false) BigDecimal maxPrice,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<AdSearchResponse> adsPage = adService.getAllAds(title, categoryId, condition, minPrice, maxPrice, pageable);
        return ResponseEntity.ok(PageResponse.of(adsPage));
    }

    @PutMapping("/{id}")
    public ResponseEntity<AdResponse> updateAd(
            @PathVariable UUID id,
            @Valid @RequestPart("request") AdUpdateRequest adUpdateRequest,
            @RequestPart(value = "images", required = false) List<MultipartFile> images,
            @AuthenticationPrincipal User currentUser
    ) {
        AdResponse updatedAd = adService.updateAd(id, adUpdateRequest, images, currentUser);
        return ResponseEntity.ok(updatedAd);
    }
}
