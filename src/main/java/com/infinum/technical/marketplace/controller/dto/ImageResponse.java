package com.infinum.technical.marketplace.controller.dto;

import com.infinum.technical.marketplace.model.Image;

public record ImageResponse(
        String url,
        String s3Key,
        String contentType,
        long size
) {
    public ImageResponse(Image image, String url) {
        this(
                url,
                image.getS3Key(),
                image.getContentType(),
                image.getSizeBytes()
        );
    }
}
