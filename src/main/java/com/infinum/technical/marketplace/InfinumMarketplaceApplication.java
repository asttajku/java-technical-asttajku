package com.infinum.technical.marketplace;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class InfinumMarketplaceApplication {

    public static void main(String[] args) {
        SpringApplication.run(InfinumMarketplaceApplication.class, args);
    }

}
