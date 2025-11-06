package com.infinum.technical.marketplace.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.auth.credentials.AwsBasicCredentials;
import software.amazon.awssdk.auth.credentials.StaticCredentialsProvider;
import software.amazon.awssdk.regions.Region;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.S3Configuration;

import java.net.URI;

@Configuration
public class R2Config {
    private final String accessKeyId;
    private final String secretAccessKey;
    private final String endpointUrl;

    public R2Config(R2ConfigProperties config) {
        this.accessKeyId = config.getAccessKeyId();
        this.secretAccessKey = config.getSecretAccessKey();
        this.endpointUrl = config.getEndpointUrl();
    }

    @Bean
    public S3Client r2S3Client() {
        return S3Client.builder()
                .credentialsProvider(StaticCredentialsProvider.create(
                        AwsBasicCredentials.create(accessKeyId, secretAccessKey)
                ))
                .endpointOverride(URI.create(endpointUrl))
                .region(Region.of("auto"))
                .serviceConfiguration(S3Configuration.builder()
                        .pathStyleAccessEnabled(true)
                        .build())
                .build();
    }

}
