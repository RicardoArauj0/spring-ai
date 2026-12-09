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
        // You can add a default system prompt in the builder. This will be available for all chats.
        // this.chatClient = chatClient.defaultSystem("You are a helpful Java advisor. Don't answer any other question that is not related to the programming world. If " +
        //        "the user asks a question that is not related from programming, politely inform the user that you are a Java advisor");
    }

    @GetMapping()
    public String getAdvice(@RequestParam("message") String message) {
        return chatClient.prompt()
                .user(message)
                .call()
                .content();
    }

    @GetMapping("/system-prompt")
    public String getAdviceWithSystemPrompt(@RequestParam("message") String message) {
        return chatClient.prompt()
                .system("You are a helpful Java advisor. Don't answer any other question that is not related to the programming world. If " +
                        "the user asks a question that is not related from programming, politely inform the user that you are a Java advisor.")
                .user(message)
                .call()
                .content();
    }
}
