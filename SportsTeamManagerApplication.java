package com.sports.manager;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class SportsTeamManagerApplication {
    public static void main(String[] args) {
        SpringApplication.run(SportsTeamManagerApplication.class, args);
    }
}
