package dev.chetan.ragchat.docs;

/** A small piece of a document. Retrieval works on chunks, not whole documents. */
public record Chunk(String id, String documentName, int page, String text) {
}
