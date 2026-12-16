package com.springai.demo.controller;

import com.springai.demo.model.CourseSummary;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.Resource;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Flux;

import java.util.Map;

@RestController
@RequestMapping("/advisor")
@Slf4j
public class AdvisorController {

    private final ChatClient chatClient;
    private final SessionService sessionService;


    @Value("classpath:/prompts/recipe-prompt.st")
    private Resource recipePrompt;

    public AdvisorController(ChatClient.Builder chatClient, SessionService sessionService) {
        this.chatClient = chatClient.build();
        this.sessionService = sessionService;
        // You can add a default system prompt in the builder. This will be available for all chats.
        // this.chatClient = chatClient.defaultSystem("You are a helpful Java advisor. Don't answer any other question that is not related to the programming world. If " +
        //        "the user asks a question that is not related from programming, politely inform the user that you are a Java advisor");
    }

    @GetMapping()
    public String getAdvice(@RequestParam("message") String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(new SimpleLoggerAdvisor())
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

    @GetMapping("/structured")
    public CourseSummary structuredResponse(@RequestParam("topic") String topic) {
        PromptTemplate template = new PromptTemplate("""
                          Create a course summary for the following topic: {topic}.
                          It needs to contain the following info: string title, string level,
                           list learningObjectives (5 to 6) and int hours to complete.
                       """);

        Prompt prompt = template.create(Map.of("topic", topic));

        var courseSummary = chatClient.prompt(prompt)
                .call()
                .entity(CourseSummary.class);
        if (courseSummary != null) {
            log.info(courseSummary.toString());
            return courseSummary;
        }
        return null;
    }

    @GetMapping(value = "/streaming", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<String> streamingResponse(@RequestParam("topic") String topic) {
        PromptTemplate templateStreamingPrompt = new PromptTemplate("""
                          Give me 5 fun facts about: {topic}.
                          1 fact per line.
                       """);

        Prompt prompt = templateStreamingPrompt.create(Map.of("topic", topic));

        return chatClient.prompt(prompt)
                .stream()
                .content();

    }

    @GetMapping(value = "/memory")
    public String getAdviceWithMemory(@RequestParam("sessionId") String sessionId, @RequestParam("message") String message) {
        return chatClient.prompt()
                .user(message)
                .advisors(SessionAdvisors.builder(sessionService).build())
                .advisors(SessionAdvisors.session(sessionId))
                .advisors(new SimpleLoggerAdvisor())
                .call()
                .content();
    }
}
