# Chat with your Docs: RAG with Spring Boot and Claude

Upload PDFs, Markdown or text files (runbooks, API docs, policies) and ask questions. Answers **stream in live**, are grounded **only in your documents**, and cite numbered sources with document and page.

It comes preloaded with three sample runbooks (payment service, Kafka consumer lag, incident severity), so it works on first run.

Built with **Java 21, Spring Boot 3, Apache PDFBox and the official [Anthropic Java SDK](https://github.com/anthropics/anthropic-sdk-java)**.

## What this project demonstrates

| Skill | Where |
|---|---|
| **RAG pipeline**: ingest → chunk → index → retrieve → generate | `docs/` and `chat/` packages |
| Chunking with overlap at sentence/paragraph boundaries | [`Chunker`](src/main/java/dev/chetan/ragchat/docs/Chunker.java) |
| **BM25 retrieval** implemented from scratch | [`Bm25Retriever`](src/main/java/dev/chetan/ragchat/docs/Bm25Retriever.java) |
| Pluggable retriever, ready for embeddings + pgvector | [`Retriever`](src/main/java/dev/chetan/ragchat/docs/Retriever.java) |
| Grounded prompting with citations and an "I don't know" path | [`ChatService`](src/main/java/dev/chetan/ragchat/chat/ChatService.java) |
| **Streaming** tokens to the browser with Server-Sent Events and virtual threads | [`ChatController`](src/main/java/dev/chetan/ragchat/chat/ChatController.java), `ClaudeService.stream` |

## Architecture

```
            ┌───────────── ingestion ─────────────┐
 upload ──► │ PDFBox text per page ──► Chunker ──► │──► Retriever index (BM25, in memory)
            └─────────────────────────────────────┘
                                                          │ top 5 chunks
 question ───────────────────────────────────────────────►│
                                                          ▼
                                   prompt = system rules + <sources> + question
                                                          │
                                                          ▼
                                       Claude (streaming) ──► SSE ──► browser
```

**Why BM25 first?** It needs no extra infrastructure and works well for technical documents full of exact terms (`HikariPool`, `max.poll.interval.ms`). The natural next step is **hybrid search**: add an embeddings-based `Retriever` backed by PostgreSQL + pgvector and merge the two rankings.

## Run it

Prerequisites: JDK 21+ and Maven (or import into Eclipse/IntelliJ as a Maven project).

```bash
ant auth login                       # or: export ANTHROPIC_API_KEY=sk-ant-...
mvn spring-boot:run
```

Open http://localhost:8083 and try:

- *What should I do when the database connection pool is exhausted?*
- *Consumer lag is only on one partition. What's the likely cause?*
- *Who must be told about a SEV1 payments outage, and how quickly?*
- *What's our holiday policy?* (should answer that it isn't in the documents)

## API

| Method | Path | Description |
|---|---|---|
| `GET` | `/api/documents` | Loaded documents and their chunk counts |
| `POST` | `/api/documents` | Upload a `.pdf`, `.md` or `.txt` (multipart `file`) |
| `DELETE` | `/api/documents` | Clear the index |
| `GET` | `/api/chat?q=...` | SSE stream: `sources`, `token`…, then `done` or `error` |

## Ideas to extend

- Embeddings + pgvector `Retriever` and hybrid ranking
- Multi-turn chat that remembers earlier questions
- A retrieval eval: 20 questions with the chunk that should be found, measured as recall@5
- Persist the index so uploads survive restarts
