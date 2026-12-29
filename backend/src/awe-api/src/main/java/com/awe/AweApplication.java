package com.awe;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class AweApplication {
    public static void main(String[] args) {
        SpringApplication.run(AweApplication.class, args);
    }
}
