package com.barberconnect;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BarberConnectApplication {

    public static void main(String[] args) {
        SpringApplication.run(BarberConnectApplication.class, args);
    }
}
