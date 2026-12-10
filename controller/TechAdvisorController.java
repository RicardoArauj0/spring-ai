package com.springai.demo.controller;

import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/advisor")
public class TechAdvisorController {

    private final ChatClient chatClient;

    @Value("classpath:/prompts/recipe-prompt.st")
    private Resource recipePrompt;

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
                .system("""
                        You are a helpful Java advisor. Don't answer any other question that is not related to the programming world.
                        If the user asks a question that is not related from programming,
                        politely inform the user that you are a Java advisor.
                        """)
                .user(message)
                .call()
                .content();
    }

    @GetMapping("prompt-template")
    public String promptTemplate(@RequestParam("language") String language, @RequestParam("task") String task) {
        PromptTemplate template = new PromptTemplate("""
                          Provide a short {language} code sniped for the following task: {task}.
                       """);

        Prompt prompt = template.create(Map.of("language", language, "task", task));

        return chatClient.prompt(prompt)
                .call()
                .content();
    }

    @GetMapping("prompt-template-file")
    public String promptTemplateFile(@RequestParam("ingredients") String ingredients) {
        PromptTemplate template = new PromptTemplate(recipePrompt);

        Prompt prompt = template.create(Map.of("ingredients", ingredients));

        return chatClient.prompt(prompt)
                .call()
                .content();
    }
}
