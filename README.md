# JobCopilot

AI-powered job search assistant built with Java 25, Spring Boot 4.1 and Spring AI 2.0. Structures job offers, matches them to a candidate profile with pgvector, prepares interviews with cited RAG, and tracks applications through tool calling and MCP. Local-first LLMs (Ollama), Anthropic for fine analysis.

> Learning project, built step by step. This repository only contains fictional data.

## Stack

| Area | Choice |
|---|---|
| Language and framework | Java 25, Spring Boot 4.1, Spring Modulith 2.1, Maven |
| AI | Spring AI 2.0 |
| Models | Ollama (local, default for personal data), Anthropic (cloud) |
| Data | PostgreSQL 18 + pgvector, Flyway |
| Tests | JUnit 5, Testcontainers, WireMock |
| Tooling | Docker Compose, GitHub Actions, Claude Code |

## Repository layout

```
labs/      raw LLM API experiments
app/       Spring Boot application, one Spring Modulith module per feature:
           offers, profile, matching, knowledge, prep, applications, coach, mcp, platform
evals/     evaluation suite (built with -Pevals)
docs/      architecture decision records, evaluation and security reports
```

## Getting started

Prerequisites: JDK 25 and Docker.

```bash
./mvnw verify                    # build and unit tests
./mvnw -pl app spring-boot:run   # starts Postgres + pgvector and Ollama from compose.yaml, then the app on :8080
```

Import a resume (PDF, read by the local model only) and read the profile back. A fictional one is provided:

```bash
curl -F file=@app/src/test/resources/profile/cv-fictif.pdf localhost:8080/api/profile/cv
curl localhost:8080/api/profile
```

Each new offer gets its embedding (`bge-m3`) in the background. After a change of embedding model, or for older offers:

```bash
curl -X POST localhost:8080/api/matching/reindex
```

The 10 offers closest to the profile, with optional filters (`contract`, `remote`, `seniority`, `minDailyRate`):

```bash
curl 'localhost:8080/api/offers/matches?contract=FREELANCE&minDailyRate=500'
```

API keys (for example `ANTHROPIC_API_KEY`) are read from environment variables and never committed.
