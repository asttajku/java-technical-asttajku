package com.infinum.technical.marketplace.model;

import java.util.List;
import java.util.UUID;

public class ImageFixtures {

    public static Image generateJpegImage() {
        return new Image(
                UUID.randomUUID() + "_image.jpeg",
                "image/jpeg",
                204800L
        );
    }

    public static Image generatePngImage() {
        return new Image(
                UUID.randomUUID() + "_image.png",
                "image/png",
                102400L
        );
    }

    public static List<Image> generateTwoImages() {
        return List.of(generateJpegImage(), generatePngImage());
    }

    public static List<Image> generateThreeImages() {
        return List.of(
                new Image(UUID.randomUUID() + "_image1.jpeg", "image/jpeg", 204800L),
                new Image(UUID.randomUUID() + "_image2.png", "image/png", 102400L),
                new Image(UUID.randomUUID() + "_image3.jpeg", "image/jpeg", 307200L)
        );
    }
}
