# LangChain4j with Spring Boot: companion code

Code for the book *LangChain4j with Spring Boot*. Spring Boot 4.2.1, LangChain4j 1.25.0, Java 21.

## What you need

- JDK 21 or newer. Maven is not needed, the wrapper (`./mvnw`) downloads it.
- **No API key to run the tests.** They use scripted models and a small fake of the OpenAI HTTP API.
- To talk to a real model: an OpenAI API key, or [Ollama](https://ollama.com) (module `m01-setup`).

## Run the tests

```bash
./mvnw test                         # everything
./mvnw test -pl m08-tools           # one module
./mvnw test -pl m13-observability -am   # a module that uses m00-test-support
```

## Run an application

```bash
cp .env.example .env                # fill in OPENAI_API_KEY, never commit this file
export OPENAI_API_KEY=...
./mvnw spring-boot:run -pl m01-setup
curl "http://localhost:8080/hello?message=Hello"
```

With Ollama instead of OpenAI: `./mvnw spring-boot:run -pl m01-setup -Dspring-boot.run.profiles=ollama`

The capstone:

```bash
DEMO_PASSWORD=change-me ./mvnw spring-boot:run -pl m16-capstone
curl -u anna:change-me -H 'Content-Type: application/json' \
     -d '{"text":"How long is the warranty on my frame?"}' http://localhost:8080/support/messages
```

## Modules and chapters

| Module | Chapters | What it shows |
|---|---|---|
| m00-test-support | 7 | A small fake of the OpenAI HTTP API |
| m01-setup | 2 | Starters, BOM, OpenAI and Ollama profiles |
| m02-chat-streaming | 3 | Requests, responses, JSON schema, streaming |
| m03-ai-services | 4 | `@AiService`, prompts, wiring, two models |
| m04-memory | 5 | Chat memory per conversation, kept in a database |
| m05-structured | 6 | Typed answers, Bean Validation, error responses |
| m06-testing | 7 | Scripted models, evaluation, tests with a real model |
| m07-embeddings-rag | 8, 9 | Embeddings, pgvector, retrieval, reranking |
| m08-tools | 10 | Tools, approval, limits, tool errors |
| m09-mcp | 11 | MCP client and server, stdio and HTTP |
| m10-guardrails | 12 | Input, output and tool guardrails |
| m11-agentic | 13 | Sequence, loop, parallel and conditional workflows |
| m12-supervisor-hitl | 14, 15 | Supervisor, human in the loop, restart, A2A |
| m13-observability | 16 | Metrics, observations, cost, invocation log |
| m14-web-streaming | 17 | Server-sent events, errors, cancellation |
| m15-security-caching | 18 | Sign-in, limits, caching, deletion |
| m16-capstone | 20 | A support assistant that uses all of it |
| m17-spring-ai | 19 | The workshop assistant with Spring AI |

## Tests that need more

| Test | Needs | Command |
|---|---|---|
| `PgVectorIT` | PostgreSQL with pgvector: `docker compose -f m07-embeddings-rag/compose.yaml up -d` | `PGVECTOR_URL=jdbc:postgresql://localhost:5432/fernhill ./mvnw test -pl m07-embeddings-rag -Dtest=PgVectorIT` |
| `WorkshopAssistantIT` | An OpenAI key. Costs money. | `OPENAI_API_KEY=... ./mvnw verify -pl m06-testing -Preal-model` |

## License

MIT, see [LICENSE](LICENSE).
