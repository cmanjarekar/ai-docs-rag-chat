package dev.chetan.ragchat.docs;

import java.util.List;

/**
 * Finds the chunks most relevant to a question.
 *
 * <p>The default implementation is {@link Bm25Retriever} (keyword ranking, no extra services).
 * To move to semantic search, add an implementation that stores embeddings in PostgreSQL + pgvector
 * and queries by cosine distance. Nothing else in the app has to change.
 */
public interface Retriever {

    void add(List<Chunk> chunks);

    List<Chunk> search(String query, int topK);

    void clear();
}
