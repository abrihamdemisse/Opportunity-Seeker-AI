package com.dbu.opportunityseeker;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class OpportunitySeekerApplication {

    public static void main(String[] args) {
        SpringApplication.run(OpportunitySeekerApplication.class, args);
    }
}
