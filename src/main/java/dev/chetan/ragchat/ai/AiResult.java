package dev.chetan.ragchat.ai;

/** A typed model answer plus the cost/latency numbers worth showing in a portfolio. */
public record AiResult<T>(T value, long inputTokens, long outputTokens, long latencyMs) {
}
