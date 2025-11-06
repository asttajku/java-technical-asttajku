package com.infinum.technical.marketplace.controller;

import com.infinum.technical.marketplace.controller.dto.AdResponse;
import com.infinum.technical.marketplace.controller.dto.ChangePasswordRequest;
import com.infinum.technical.marketplace.controller.dto.PageResponse;
import com.infinum.technical.marketplace.controller.dto.UserResponse;
import com.infinum.technical.marketplace.model.AdStatus;
import com.infinum.technical.marketplace.model.User;
import com.infinum.technical.marketplace.service.AdService;
import com.infinum.technical.marketplace.service.UserService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/v1/users")
public class UserController {
    private final UserService userService;
    private final AdService adService;

    public UserController(UserService userService, AdService adService) {
        this.userService = userService;
        this.adService = adService;
    }

    @GetMapping
    public ResponseEntity<PageResponse<UserResponse>> getAllUsers(
            @RequestParam(required = false) String search,
            @RequestParam(required = false) Boolean active,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable) {
        Page<UserResponse> users = userService.getAllUsers(search, active, pageable);
        return ResponseEntity.ok(PageResponse.of(users));
    }

    @GetMapping("/me")
    public ResponseEntity<UserResponse> getCurrentUserData(@AuthenticationPrincipal User currentUser) {
        UserResponse userResponse = userService.getUserData(currentUser.getId()).orElseThrow();
        return ResponseEntity.ok(userResponse);
    }

    @GetMapping("/me/ads")
    public ResponseEntity<PageResponse<AdResponse>> getCurrentUserAds(
            @AuthenticationPrincipal User currentUser,
            @RequestParam(required = false) AdStatus status,
            @PageableDefault(size = 20, sort = "createdAt", direction = Sort.Direction.DESC) Pageable pageable
    ) {
        Page<AdResponse> userAds = adService.getAdsByUserId(
                currentUser.getId(),
                status,
                pageable
        );
        return ResponseEntity.ok(PageResponse.of(userAds));
    }

    @PutMapping("/me/change-password")
    public ResponseEntity<Void> changePassword(
            @AuthenticationPrincipal User currentUser,
            @Valid @RequestBody ChangePasswordRequest request
    ) {
        userService.changePassword(currentUser.getId(), request);
        return ResponseEntity.ok().build();
    }
}
