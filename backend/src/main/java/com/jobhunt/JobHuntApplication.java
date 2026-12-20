package com.jobhunt;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.autoconfigure.security.servlet.UserDetailsServiceAutoConfiguration;

// The exclude stops Spring from creating a default password login we don't use.
@SpringBootApplication(exclude = UserDetailsServiceAutoConfiguration.class)
public class JobHuntApplication {
    public static void main(String[] args) {
        SpringApplication.run(JobHuntApplication.class, args);
    }
}
