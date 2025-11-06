package com.infinum.technical.marketplace.model;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Positive;

@Embeddable
public class Image {
    @NotBlank
    @Column(name = "s3_key", nullable = false)
    private String s3Key;

    @NotBlank
    @Pattern(regexp = "^image/(jpeg|png)$", message = "Only jpeg/png allowed")
    @Column(name = "content_type", nullable = false, length = 50)
    private String contentType;

    @Positive
    @Max(5_242_880)
    @Column(name = "size_bytes", nullable = false)
    private long sizeBytes;

    public Image() {
    }

    public Image(String s3Key, String contentType, long sizeBytes) {
        this.s3Key = s3Key;
        this.contentType = contentType;
        this.sizeBytes = sizeBytes;
    }

    // Getters and setters

    public String getS3Key() {
        return s3Key;
    }

    public void setS3Key(String s3Key) {
        this.s3Key = s3Key;
    }

    public String getContentType() {
        return contentType;
    }

    public void setContentType(String contentType) {
        this.contentType = contentType;
    }

    public long getSizeBytes() {
        return sizeBytes;
    }

    public void setSizeBytes(long sizeBytes) {
        this.sizeBytes = sizeBytes;
    }
}
