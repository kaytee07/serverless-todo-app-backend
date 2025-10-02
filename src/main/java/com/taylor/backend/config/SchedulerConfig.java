package com.taylor.backend.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import software.amazon.awssdk.services.scheduler.SchedulerClient;

@Configuration
public class SchedulerConfig {
    @Bean
    public SchedulerClient schedulerClient() {
        return SchedulerClient.create();
    }
}