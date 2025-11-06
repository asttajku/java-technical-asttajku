package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Advertisement;

import java.util.List;

public class AdSearchResponseFixtures {
    private static final String BASE_URL = "https://example.com/";

    public static AdSearchResponse generateAdSearchResponse(Advertisement ad) {
        List<ImageResponse> imageResponseList = ad.getImages().stream()
                .map(image -> new ImageResponse(
                        image,
                        BASE_URL + image.getS3Key()
                ))
                .toList();
        return new AdSearchResponse(ad, imageResponseList);
    }
}
