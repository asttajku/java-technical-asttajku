package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.config.R2ConfigProperties;
import com.infinum.technical.marketplace.exception.ImageUploadException;
import com.infinum.technical.marketplace.model.Image;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.UUID;

@Service
public class ImageStorageService {
    private static final Set<String> ALLOWED_TYPES = Set.of("image/jpeg", "image/png");

    private static final Logger logger = LoggerFactory.getLogger(ImageStorageService.class);

    private final S3Client s3Client;
    private final String bucketName;
    private final String publicUrl;

    public ImageStorageService(S3Client s3Client, R2ConfigProperties configProperties) {
        this.s3Client = s3Client;
        this.bucketName = configProperties.getBucketName();
        this.publicUrl = configProperties.getPublicUrl();
    }

    public List<Image> uploadImages(List<MultipartFile> files) {
        validateImageCount(files);

        List<Image> images = new ArrayList<>();
        for (MultipartFile file : files) {
            images.add(uploadOneImage(file));
        }
        return images;
    }

    private void validateImageCount(List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new ImageUploadException("At least one image is required");
        }
        if (files.size() > 5) {
            throw new ImageUploadException("A maximum of 5 images are allowed");
        }
    }

    private void validateImage(MultipartFile file) {
        if (file.isEmpty()) {
            throw new ImageUploadException("Image file cannot be empty");
        }

        String contentType = file.getContentType();
        if (contentType == null || !ALLOWED_TYPES.contains(contentType)) {
            throw new ImageUploadException("Only JPEG and PNG images are allowed. Not: " + contentType);
        }
    }

    private Image uploadOneImage(MultipartFile file) {
        validateImage(file);

        String s3Key = generateS3Key();
        String contentType = file.getContentType();
        long fileSize = file.getSize();

        try {
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Key)
                    .contentType(contentType)
                    .contentLength(fileSize)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(file.getBytes()));
            return new Image(s3Key, contentType, fileSize);
        } catch (IOException e) {
            throw new ImageUploadException("Failed to read image file: " + e.getMessage());
        } catch (Exception e) {
            throw new ImageUploadException("Failed to upload image to R2: " + e.getMessage());
        }
    }

    private String generateS3Key() {
        String uniqueId = UUID.randomUUID().toString();
        return uniqueId + "_";
    }

    public void deleteImages(List<Image> images) {
        images.forEach(image -> {
            try {
                s3Client.deleteObject(builder -> builder.bucket(bucketName).key(image.getS3Key()).build());
            } catch (Exception e) {
                logger.error("Failed to delete image with key {}: {}", image.getS3Key(), e.getMessage());
            }
        });
    }

    public String generatePublicUrl(String s3Key) {
        return publicUrl + "/" + s3Key;
    }
}
