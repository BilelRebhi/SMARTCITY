package com.smartcity.urbanincident;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.cloud.client.discovery.EnableDiscoveryClient;
import org.springframework.cloud.openfeign.EnableFeignClients;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableDiscoveryClient
@EnableScheduling
@EnableFeignClients(basePackages = "com.smartcity.urbanincident.client")
public class UrbanIncidentApplication {

    public static void main(String[] args) {
        SpringApplication.run(UrbanIncidentApplication.class, args);
    }
}
