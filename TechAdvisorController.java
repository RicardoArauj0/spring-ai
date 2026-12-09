package com.springai.demo.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/advisor")
public class TechAdvisorController {

    private final ChatClient chatClient;

    public TechAdvisorController(ChatClient.Builder chatClient) {
        this.chatClient = chatClient.build();
    }

    @GetMapping()
    String getAdvice(@RequestParam("message") String message) {
        return chatClient.prompt()
                .user(message) // User Message
                .call()
                .content();
    }
}
