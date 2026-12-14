package dev.chetan.ragchat.ai;

import org.springframework.boot.context.properties.ConfigurationProperties;

/** Bound from the `claude.*` keys in application.properties. */
@ConfigurationProperties(prefix = "claude")
public record ClaudeProperties(String model, long maxTokens) {

    public ClaudeProperties {
        if (model == null || model.isBlank()) model = "claude-opus-5-5";
        if (maxTokens <= 0) maxTokens = 16000;
    }
}
