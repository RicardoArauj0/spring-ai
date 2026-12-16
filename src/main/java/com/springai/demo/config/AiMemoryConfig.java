package com.springai.demo.config;

import org.springframework.ai.session.InMemorySessionRepository;
import org.springframework.ai.session.SessionRepository;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class AiMemoryConfig {
    @Bean
    SessionRepository sessionRepo() { return InMemorySessionRepository.builder().build(); }
}
