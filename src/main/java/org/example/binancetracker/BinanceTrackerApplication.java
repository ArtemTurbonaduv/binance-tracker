package org.example.binancetracker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BinanceTrackerApplication {

    public static void main(String[] args) {
        SpringApplication.run(BinanceTrackerApplication.class, args);
    }
}