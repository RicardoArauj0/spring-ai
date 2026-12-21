package com.springai.demo.controller;

import com.springai.demo.model.*;
import jakarta.annotation.PostConstruct;
import org.springframework.ai.document.Document;
import org.springframework.ai.vectorstore.SearchRequest;
import org.springframework.core.io.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.ai.chat.client.advisor.SimpleLoggerAdvisor;
import org.springframework.ai.chat.prompt.Prompt;
import org.springframework.ai.chat.prompt.PromptTemplate;
import org.springframework.ai.session.SessionService;
import org.springframework.ai.session.advisor.SessionAdvisors;
import org.springframework.ai.vectorstore.VectorStore;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.io.ResourceLoader;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/advisor")
@Slf4j
public class AdvisorController {

    private final ChatClient chatClient;
    private final SessionService sessionService;
    private final VectorStore vectorStore;
    private final ResourceLoader resourceLoader;


    @Value("classpath:/prompts/recipe-prompt.st")
    private Resource recipePrompt;

    public AdvisorController(ChatClient.Builder chatClient, SessionService sessionService, VectorStore vectorStore, ResourceLoader resourceLoader) {
        this.chatClient = chatClient.build();
        this.sessionService = sessionService;
        this.vectorStore = vectorStore;
        // You can add a default system prompt in the builder. This will be available for all chats.
        // this.chatClient = chatClient.defaultSystem("You are a helpful Java advisor. Don't answer any other question that is not related to the programming world. If " +
        //        "the user asks a question that is not related from programming, politely inform the user that you are a Java advisor");
        this.resourceLoader = resourceLoader;
    }

    private static final String RAG_PROMPT = """
        You are a helpful assistant. Answer the question using ONLY the information provided \
        in the context below. If the answer is not in the context, say \
        "I don't have that information in my knowledge base."
        Be concise and factual.

        Context:
        ---
        {context}
        ---

        Question: {question}
        """;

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

    @PostMapping("/rag/ingest")
    @PostConstruct
    public IngestResult ingest() throws IOException {
        PathMatchingResourcePatternResolver resolver = new PathMatchingResourcePatternResolver();
        Resource[] resources = resolver.getResources("classpath:/rag/*.txt");
        List<Document> documents = Arrays.stream(resources)
                .map(resource -> {
                    try {

                        String content = resource.getContentAsString(StandardCharsets.UTF_8);
                        String source = extractMetaValue(content, "SOURCE:");
                        String title = extractMetaValue(content, "TITLE:");
                        String filename = resource.getFilename() != null ? resource.getFilename() : "unknown";
                        String id = UUID.nameUUIDFromBytes(filename.getBytes(StandardCharsets.UTF_8)).toString();

                        return Document.builder()
                                .id(id)
                                .text(content)
                                .metadata(Map.of("source", source, "title", title, "file", filename))
                                .build();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                })
                .toList();
        vectorStore.add(documents);
        IngestResult ingestResult = new IngestResult(documents.size(), documents.stream()
                .map(d -> (String) d.getMetadata().get("title")).toList());
        log.info(ingestResult.toString());
        return ingestResult;
    }

    @GetMapping("/rag/search")
    public List<SearchResult> ragSearch(@RequestParam String query, @RequestParam(defaultValue = "3") String topK) {
        return vectorStore.similaritySearch(SearchRequest.builder().query(query).topK(Integer.valueOf(topK)).build())
                .stream().map(SearchResult::from).toList();
    }

    @GetMapping("/rag/ask")
    public RagAnswer askRag(@RequestParam String question, @RequestParam(defaultValue = "3") String topK) {
        // 1. Retrieve most relevant documents
        List<Document> contextDocs = vectorStore.similaritySearch(
                SearchRequest.builder().query(question)
                        .topK(Integer.parseInt(topK)).build());

        // 2. Build the context
        String context = contextDocs.stream()
                .map(d -> "[" + d.getMetadata().get("title") + "]\n" + d.getText())
                .reduce((a, b) -> a + "\n\n --- \n\n" + b)
                .orElse("No relevant documents found");

        // 3. Call the model with grounded prompt
        String answer = chatClient.prompt()
                .user(u -> u.text(RAG_PROMPT)
                        .param("context", context)
                        .param("question", question))
                .call()
                .content();

        // 4. Build a citation list and the answer
        List<Citation> citations = contextDocs.stream()
                .map(Citation::from)
                .toList();

        return new RagAnswer(question, answer, citations);
    }


    private String extractMetaValue(String content, String prefix) {
        return Arrays.stream(content.split("\n"))
                .filter(line -> line.startsWith(prefix))
                .findFirst()
                .map(line -> line.substring(prefix.length()).trim())
                .orElse("unknown");
    }
}
