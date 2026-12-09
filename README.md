# springai-ai
Simple application that uses spring ai to connect with your local LLM using Ollama for simple messages.

# Spring Boot AI with Ollama

This is a sample Spring Boot application demonstrating how to integrate [Spring AI](https://spring.io/projects/spring-ai) with [Ollama](https://ollama.com/) to build a simple chat application.

## Prerequisites

- **Java 25** or higher
- **Maven**
- **Ollama** installed and running locally.

## Project Configuration

The application is configured to use the Ollama model `gemma4:latest` as defined in `application.properties`:

```properties
spring.application.name=spring-ai
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.model.chat=ollama
spring.ai.ollama.chat.model=gemma4:latest
```

## How to Run

1. **Start Ollama** and ensure you have pulled the required model. (Download Ollama here `https://ollama.com/download`)
   ```bash
   ollama run gemma4:latest
   ```

2. **Run the Spring Boot application** from the project root:
   ```bash
   ./mvnw spring-boot:run
   ```
   *(Or run the `SpringAiApplication` class directly from your IDE)*

3. **Test the Chat API**. The application exposes a REST endpoint at `/api/chat`.
   You can test it using a browser, Postman, or `curl`:
   ```bash
   GET "http://localhost:8080/advisor?message=Explain spring boot in 4 phrases"
   ```

## Dependencies

- **Spring Boot Web** (`spring-boot-starter-webmvc`)
- **Spring AI Ollama** (`spring-ai-starter-model-ollama`)

## Project Structure Basics

- `TechAdvisorController.java`: Defines the REST API endpoint and uses `ChatClient` to send prompts to the Ollama model and return its response.
- `SpringAiApplication.java`: The main Spring Boot application class.

## If you want to use other LLM provider like OpenAI
Remove Ollama dependency and add the OpenAi dependency:
```bash
<dependency>
  <groupId>org.springframework.ai</groupId>
  <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>
```

- You need to create a OpenAI key in [API Keys page](https://platform.openai.com/account/api-keys)
- Export this KEY in your system export `export OPENAI_API_KEY=<your-openai-api-key>`
- In you `.properties` file, you remove the `ollama` configs and add the OpenAI config: `spring.ai.openai.api-key=<your-openai-api-key>`


