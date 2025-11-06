package com.infinum.technical.marketplace.service;

import com.infinum.technical.marketplace.config.R2ConfigProperties;
import com.infinum.technical.marketplace.exception.ImageUploadException;
import com.infinum.technical.marketplace.model.Image;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.multipart.MultipartFile;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.PutObjectRequest;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ImageStorageServiceTest {
    @Mock
    private S3Client s3Client;
    @Mock
    private R2ConfigProperties r2ConfigProperties;

    private ImageStorageService imageStorageService;

    private static final String BUCKET_NAME = "test-bucket";
    private static final String PUBLIC_URL = "https://pub-test.r2.dev";

    @BeforeEach
    void setUp() {
        given(r2ConfigProperties.getBucketName()).willReturn(BUCKET_NAME);
        given(r2ConfigProperties.getPublicUrl()).willReturn(PUBLIC_URL);

        imageStorageService = new ImageStorageService(s3Client, r2ConfigProperties);
    }

    private MultipartFile createJpegFile(long size) throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        given(file.isEmpty()).willReturn(false);
        given(file.getContentType()).willReturn("image/jpeg");
        given(file.getSize()).willReturn(size);
        given(file.getBytes()).willReturn(new byte[(int) size]);
        return file;
    }

    private MultipartFile createPngFile(long size) throws IOException {
        MultipartFile file = mock(MultipartFile.class);
        given(file.isEmpty()).willReturn(false);
        given(file.getContentType()).willReturn("image/png");
        given(file.getSize()).willReturn(size);
        given(file.getBytes()).willReturn(new byte[(int) size]);
        return file;
    }

    @Test
    void uploadImages_ValidFiles_ShouldUploadSuccessfully() throws IOException {
        // Given
        MultipartFile file1 = createJpegFile(2 * 1024 * 1024);
        MultipartFile file2 = createPngFile(3 * 1024 * 1024);
        List<MultipartFile> files = List.of(file1, file2);

        // When
        List<Image> result = imageStorageService.uploadImages(files);

        // Then
        assertThat(result).hasSize(2);
        assertThat(result.getFirst().getContentType()).isEqualTo("image/jpeg");
        assertThat(result.getFirst().getSizeBytes()).isEqualTo(2 * 1024 * 1024);
        assertThat(result.getLast().getContentType()).isEqualTo("image/png");
        assertThat(result.getLast().getSizeBytes()).isEqualTo(3 * 1024 * 1024);
    }

    @Test
    void uploadImages_ExceedMaxImageCount_ShouldThrowException() {
        // Given
        List<MultipartFile> files = new ArrayList<>();
        for (int i = 0; i < 6; i++) {
            files.add(mock(MultipartFile.class));
        }

        // When / Then
        assertThatThrownBy(() -> imageStorageService.uploadImages(files))
                .isInstanceOf(ImageUploadException.class)
                .hasMessage("A maximum of 5 images are allowed");

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void uploadImages_EmptyFile_ShouldThrowException() {
        // Given
        MultipartFile emptyFile = mock(MultipartFile.class);
        given(emptyFile.isEmpty()).willReturn(true);
        List<MultipartFile> files = List.of(emptyFile);

        // When / Then
        assertThatThrownBy(() -> imageStorageService.uploadImages(files))
                .isInstanceOf(ImageUploadException.class)
                .hasMessage("Image file cannot be empty");

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void uploadImages_InvalidFileType_ShouldThrowException() {
        // Given
        MultipartFile invalidFile = mock(MultipartFile.class);
        given(invalidFile.isEmpty()).willReturn(false);
        given(invalidFile.getContentType()).willReturn("application/pdf");
        List<MultipartFile> files = List.of(invalidFile);

        // When / Then
        assertThatThrownBy(() -> imageStorageService.uploadImages(files))
                .isInstanceOf(ImageUploadException.class)
                .hasMessageContaining("Only JPEG and PNG images are allowed");

        verify(s3Client, never()).putObject(any(PutObjectRequest.class), any(RequestBody.class));
    }

    @Test
    void deleteImages_WithValidImages_ShouldDeleteSuccessfully() {
        // Given
        List<Image> images = List.of(
                new Image("images/image1.jpeg", "image/jpeg", 2 * 1024 * 1024L),
                new Image("images/image2.png", "image/png", 3 * 1024 * 1024L)
        );

        // When
        imageStorageService.deleteImages(images);

        // Then
        verify(s3Client, times(2)).deleteObject(any(Consumer.class));
    }

    @Test
    void deleteImages_EmptyImageList_ShouldNotCallDelete() {
        // Given
        List<Image> images = new ArrayList<>();

        // When
        imageStorageService.deleteImages(images);

        // Then
        verify(s3Client, never()).deleteObject(any(Consumer.class));
    }

    @Test
    void deleteImages_WhenDeleteFail_ShouldLogErrorAndContinue() {
        // Given
        List<Image> images = List.of(
                new Image("images/image1.jpeg", "image/jpeg", 2 * 1024 * 1024L),
                new Image("images/image2.png", "image/png", 3 * 1024 * 1024L)
        );

        doThrow(new RuntimeException("Delete failed")).when(s3Client).deleteObject(any(Consumer.class));

        // When
        imageStorageService.deleteImages(images);

        // Then
        verify(s3Client, times(2)).deleteObject(any(Consumer.class));
    }

    @Test
    void generatePublicUrl_ValidImage_ShouldReturnCorrectUrl() {
        // Given
        Image image = new Image();
        image.setS3Key("images/test-image.jpeg");

        // When
        String publicUrl = imageStorageService.generatePublicUrl(image.getS3Key());

        // Then
        assertThat(publicUrl).isEqualTo(PUBLIC_URL + "/images/test-image.jpeg");
    }
}
