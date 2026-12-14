package dev.chetan.ragchat.docs;

import java.util.ArrayList;
import java.util.List;

/**
 * Splits text into overlapping chunks of roughly {@code size} characters, breaking at paragraph
 * or sentence boundaries where possible. The overlap stops an answer being split across two chunks.
 */
public final class Chunker {

    private final int size;
    private final int overlap;

    public Chunker(int size, int overlap) {
        if (overlap >= size) throw new IllegalArgumentException("overlap must be smaller than size");
        this.size = size;
        this.overlap = overlap;
    }

    public List<Chunk> chunk(String documentName, int page, String text) {
        List<Chunk> chunks = new ArrayList<>();
        String clean = text.replace("\r", "").strip();
        int start = 0;
        int n = 0;
        while (start < clean.length()) {
            int end = Math.min(start + size, clean.length());
            if (end < clean.length()) {
                int para = clean.lastIndexOf("\n\n", end);
                int sentence = clean.lastIndexOf(". ", end);
                int boundary = Math.max(para, sentence);
                if (boundary > start + size / 2) end = boundary + 1;
            }
            String piece = clean.substring(start, end).strip();
            if (!piece.isEmpty()) {
                chunks.add(new Chunk(documentName + "#p" + page + "-" + n++, documentName, page, piece));
            }
            if (end >= clean.length()) break;
            start = Math.max(end - overlap, start + 1);
        }
        return chunks;
    }
}
