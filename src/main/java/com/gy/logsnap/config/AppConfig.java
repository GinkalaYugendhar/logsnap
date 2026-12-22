package com.gy.logsnap.config;

import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import java.time.Clock;
import java.time.ZoneId;

@Configuration
public class AppConfig {

    /** Single time source so business rules (attendance, payroll) are testable. */
    @Bean
    public Clock clock(AppProperties props) {
        String zone = props.timezone() == null || props.timezone().isBlank() ? "Asia/Kolkata" : props.timezone();
        return Clock.system(ZoneId.of(zone));
    }
}
