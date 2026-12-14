package dev.chetan.ragchat.docs;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

/** Retrieval is plain Java, so it can be tested without calling the model. */
class RetrievalTest {

    @Test
    void chunkerSplitsLongTextWithOverlap() {
        String text = "Sentence number one is here. ".repeat(100);
        List<Chunk> chunks = new Chunker(200, 50).chunk("doc.md", 1, text);

        assertThat(chunks).hasSizeGreaterThan(5);
        assertThat(chunks).allSatisfy(c -> assertThat(c.text().length()).isLessThanOrEqualTo(201));
        assertThat(chunks.get(0).id()).isEqualTo("doc.md#p1-0");
    }

    @Test
    void bm25RanksTheRelevantChunkFirst() {
        Bm25Retriever retriever = new Bm25Retriever();
        retriever.add(List.of(
                new Chunk("1", "kafka.md", 1, "Consumer lag on one partition usually means a poison message."),
                new Chunk("2", "payments.md", 1, "Roll back the payment-service deployment with kubectl rollout undo."),
                new Chunk("3", "policy.md", 1, "SEV1 incidents need an incident commander within 5 minutes.")));

        List<Chunk> results = retriever.search("how do I roll back a deployment?", 2);

        assertThat(results).isNotEmpty();
        assertThat(results.get(0).id()).isEqualTo("2");
    }

    @Test
    void noMatchReturnsEmpty() {
        Bm25Retriever retriever = new Bm25Retriever();
        retriever.add(List.of(new Chunk("1", "a.md", 1, "kafka consumer lag")));
        assertThat(retriever.search("zebra", 5)).isEmpty();
    }
}
