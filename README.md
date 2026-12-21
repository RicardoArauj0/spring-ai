# springai-ai
Simple application that uses Spring AI to connect with your local LLM using Ollama, alongside PostgreSQL (`pgvector`) and Google GenAI embeddings for chat memory and RAG.

# Spring Boot AI with Ollama

This is a sample Spring Boot application demonstrating how to integrate [Spring AI](https://spring.io/projects/spring-ai) with [Ollama](https://ollama.com/) to build an AI assistant featuring prompt templates, structured outputs, streaming, JDBC session memory, and Retrieval-Augmented Generation (RAG).

## Prerequisites

- **Java 25** or higher
- **Maven**
- **Docker & Docker Compose** (for PostgreSQL with `pgvector` and Adminer)
- **Ollama** installed and running locally.
- **Google Gemini API Key** (for generating text embeddings)

## Project Configuration

Update `src/main/resources/application.properties` with the following configuration to set up Ollama for chat, Google GenAI for embeddings, and PostgreSQL for session memory and vector storage:

```properties
spring.application.name=spring-ai
spring.ai.ollama.base-url=http://localhost:11434
spring.ai.model.chat=ollama
# Since we are configuring ollama as the chat model and also have the google genai embedding
# as a dependency, we need to specify which embedding model to use to avoid a startup error
spring.ai.model.embedding=google-genai
spring.ai.ollama.chat.model=gemma4:latest
logging.level.org.springframework.ai.chat.client.advisor=DEBUG

# Database
spring.datasource.url=jdbc:postgresql://localhost:5432/postgres
spring.datasource.username=postgres
spring.datasource.password=example
# Automatically creates ai_session, ai_session_event, and ai_session_index on startup
spring.ai.session.repository.jdbc.initialize-schema=always

# Google GenAI Embedding Model
spring.ai.google.genai.embedding.api-key=\${GEMINI_API_KEY}
spring.ai.google.genai.embedding.text.model=gemini-embedding-001
spring.ai.google.genai.embedding.text.task-type=RETRIEVAL_DOCUMENT
spring.ai.google.genai.embedding.text.dimensions=768

# PGvector Store Configuration
spring.ai.vectorstore.pgvector.initialize-schema=true
spring.ai.vectorstore.pgvector.dimensions=768
```

## Database Setup (Docker Compose)

The project includes a `docker-compose.yml` file that spins up PostgreSQL 17 with the `pgvector` extension (for storing chat sessions and vector embeddings) and Adminer (a web-based database management UI).

1. **Start the containers** in detached mode from the project root:
   ```bash
   docker compose up -d
   ```

2. **Access the services**:
   - **PostgreSQL (`pgvector`)**: Available at `localhost:5432` (User: `postgres`, Password: `example`, Database: `postgres`). Spring AI automatically creates the required session and vector tables when the app starts.
   - **Adminer**: Open `http://localhost:8081` in your browser and log in using System `PostgreSQL`, Server `db`, Username `postgres`, and Password `example` to inspect stored sessions and embeddings.

3. **Stop the containers** when you are done:
   ```bash
   docker compose down
   ```

## How to Run

1. **Export your Gemini API key**:
   ```bash
   export GEMINI_API_KEY=<your-gemini-api-key>
   ```

2. **Start Docker Compose** (see section above) so the database is ready before the application boots.

3. **Start Ollama** and ensure you have pulled the required model. (Download Ollama here `https://ollama.com/download`)
   ```bash
   ollama run gemma4:latest
   ```

4. **Run the Spring Boot application** from the project root:
   ```bash
   ./mvnw spring-boot:run
   ```
   *(Or run the `SpringAiApplication` class directly from your IDE)*

## API Endpoints (`/advisor`)

- **`GET /advisor?message={message}`**
  Sends a basic user prompt to the Ollama chat model and returns the plain text response. Includes `SimpleLoggerAdvisor` to log request and response details to the console.

- **`GET /advisor/system-prompt?message={message}`**
  Applies a system prompt that restricts the AI's persona to acting strictly as a Java programming advisor. If a user asks an off-topic question, the model politely declines to answer.

- **`GET /advisor/prompt-template?language={language}&task={task}`**
  Demonstrates dynamic prompt generation using an inline `PromptTemplate`. Injects the specified programming language and task into the template to return a short code snippet.

- **`GET /advisor/prompt-template-file?ingredients={ingredients}`**
  Loads an external prompt template from `classpath:/prompts/recipe-prompt.st`. Populates the template with the user's provided ingredients to generate a recipe.

- **`GET /advisor/structured?topic={topic}`**
  Maps the AI's raw text response directly into a strongly-typed Java `CourseSummary` POJO. Returns structured JSON containing the course title, difficulty level, 5–6 learning objectives, and estimated completion hours.

- **`GET /advisor/streaming?topic={topic}`**
  Streams 5 fun facts about a given topic back to the client in real time using Server-Sent Events (`text/event-stream`). Uses Project Reactor's `Flux<String>` to emit chunks as the model generates them.

- **`GET /advisor/memory?sessionId={sessionId}&message={message}`**
  Maintains conversation history across multiple requests by associating messages with a unique `sessionId`. Uses `SessionAdvisors` backed by PostgreSQL to persist and recall prior messages.

- **`POST /advisor/rag/ingest`**
  Reads all `.txt` files from `classpath:/rag/`, extracts `SOURCE` and `TITLE` metadata, and saves their vector embeddings into PGvector. This endpoint also runs automatically on application startup via `@PostConstruct`.

- **`GET /advisor/rag/search?query={query}&topK={topK}`**
  Performs a semantic similarity search directly against the PGvector store without invoking the chat LLM. Returns the top `K` (default `3`) matching document chunks and their metadata.

- **`GET /advisor/rag/ask?question={question}&topK={topK}`**
  Executes a complete Retrieval-Augmented Generation (RAG) workflow by retrieving the top `K` relevant documents and passing them as context to the LLM. Returns a grounded answer with source citations, or states that the information is missing from the knowledge base.

## Dependencies

- **Spring Boot Web** (`spring-boot-starter-webmvc`)
- **Spring AI Ollama** (`spring-ai-starter-model-ollama`)
- **Spring AI Google GenAI** (for text embeddings)
- **Spring AI PGvector Store & JDBC Session Repository**

## Project Structure Basics

- `AdvisorController.java`: Defines the `/advisor` REST endpoints demonstrating chat, prompt templates, structured outputs, streaming, session memory, and RAG.
- `SpringAiApplication.java`: The main Spring Boot application class.
- `docker-compose.yml`: Configures the local PostgreSQL (`pgvector`) database and Adminer UI.

## If you want to use other LLM provider like OpenAI
Remove Ollama dependency and add the OpenAi dependency:
```xml
<dependency>
  <groupId>org.springframework.ai</groupId>
  <artifactId>spring-ai-openai-spring-boot-starter</artifactId>
</dependency>
```

- You need to create an OpenAI key in [API Keys page](https://platform.openai.com/account/api-keys)
- Export this KEY in your system: `export OPENAI_API_KEY=<your-openai-api-key>`
- In your `application.properties` file, remove the `olla
