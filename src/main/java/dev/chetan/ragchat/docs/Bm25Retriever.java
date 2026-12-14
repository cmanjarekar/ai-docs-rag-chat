package dev.chetan.ragchat.docs;

import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * In-memory BM25 ranking, the classic search-engine relevance formula.
 * It is simple, fast and needs no extra services, which makes it a good first retriever.
 */
@Component
public class Bm25Retriever implements Retriever {

    private static final double K1 = 1.2;
    private static final double B = 0.75;
    private static final Set<String> STOP_WORDS = Set.of(
            "the", "a", "an", "and", "or", "of", "to", "in", "on", "for", "is", "are", "was", "be", "by",
            "with", "it", "this", "that", "as", "at", "from", "what", "how", "do", "does", "i", "we", "you");

    private record Indexed(Chunk chunk, Map<String, Integer> termFreq, int length) {
    }

    private final List<Indexed> index = new ArrayList<>();
    private final Map<String, Integer> docFreq = new HashMap<>();
    private long totalLength = 0;

    @Override
    public synchronized void add(List<Chunk> chunks) {
        for (Chunk chunk : chunks) {
            List<String> tokens = tokenize(chunk.documentName() + " " + chunk.text());
            Map<String, Integer> tf = new HashMap<>();
            tokens.forEach(t -> tf.merge(t, 1, Integer::sum));
            tf.keySet().forEach(t -> docFreq.merge(t, 1, Integer::sum));
            index.add(new Indexed(chunk, tf, tokens.size()));
            totalLength += tokens.size();
        }
    }

    @Override
    public synchronized List<Chunk> search(String query, int topK) {
        if (index.isEmpty()) return List.of();
        double avgLength = (double) totalLength / index.size();
        List<String> terms = tokenize(query);
        int n = index.size();

        record Scored(Chunk chunk, double score) {
        }
        List<Scored> scored = new ArrayList<>();
        for (Indexed doc : index) {
            double score = 0;
            for (String term : terms) {
                Integer tf = doc.termFreq().get(term);
                if (tf == null) continue;
                int df = docFreq.getOrDefault(term, 0);
                double idf = Math.log(1 + (n - df + 0.5) / (df + 0.5));
                score += idf * (tf * (K1 + 1)) / (tf + K1 * (1 - B + B * doc.length() / avgLength));
            }
            if (score > 0) scored.add(new Scored(doc.chunk(), score));
        }
        return scored.stream()
                .sorted(Comparator.comparingDouble(Scored::score).reversed())
                .limit(topK)
                .map(Scored::chunk)
                .toList();
    }

    @Override
    public synchronized void clear() {
        index.clear();
        docFreq.clear();
        totalLength = 0;
    }

    static List<String> tokenize(String text) {
        List<String> tokens = new ArrayList<>();
        for (String t : text.toLowerCase().split("[^a-z0-9]+")) {
            if (t.length() > 1 && !STOP_WORDS.contains(t)) tokens.add(t);
        }
        return tokens;
    }
}
