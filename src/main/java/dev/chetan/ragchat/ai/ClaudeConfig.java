package dev.chetan.ragchat.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.client.okhttp.AnthropicOkHttpClient;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ClaudeConfig {

    /**
     * Reads credentials from the environment: ANTHROPIC_API_KEY, or the profile
     * stored by `ant auth login`. Never hard-code keys in source.
     */
    @Bean
    public AnthropicClient anthropicClient() {
        return AnthropicOkHttpClient.fromEnv();
    }
}
