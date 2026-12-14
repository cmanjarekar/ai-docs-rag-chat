package dev.chetan.ragchat.ai;

import com.anthropic.client.AnthropicClient;
import com.anthropic.core.http.StreamResponse;
import com.anthropic.models.messages.ContentBlockParam;
import com.anthropic.models.messages.RawMessageStreamEvent;
import com.anthropic.models.messages.MessageCreateParams;
import com.anthropic.models.messages.StopReason;
import com.anthropic.models.messages.StructuredMessageCreateParams;
import com.anthropic.models.messages.TextBlockParam;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.function.Consumer;

/**
 * Thin wrapper around the Anthropic Java SDK.
 *
 * <p>Uses <b>structured outputs</b>: we pass a Java record type, the SDK derives a JSON schema
 * from it, and Claude's reply is guaranteed to match that schema, so we get a typed object back
 * instead of parsing free text.
 */
@Service
public class ClaudeService {

    private final AnthropicClient client;
    private final ClaudeProperties props;

    public ClaudeService(AnthropicClient client, ClaudeProperties props) {
        this.client = client;
        this.props = props;
    }

    /**
     * Streams the answer token by token, so the UI can show text as it is generated
     * instead of waiting for the whole reply.
     */
    public void stream(String systemPrompt, String userMessage, Consumer<String> onText) {
        MessageCreateParams params = MessageCreateParams.builder()
                .model(props.model())
                .maxTokens(props.maxTokens())
                .system(systemPrompt)
                .addUserMessage(userMessage)
                .build();

        try (StreamResponse<RawMessageStreamEvent> stream = client.messages().createStreaming(params)) {
            stream.stream()
                    .flatMap(event -> event.contentBlockDelta().stream())
                    .flatMap(deltaEvent -> deltaEvent.delta().text().stream())
                    .forEach(textDelta -> onText.accept(textDelta.text()));
        }
    }

    public <T> AiResult<T> structured(String systemPrompt, String userMessage, Class<T> type) {
        return structured(systemPrompt,
                List.of(ContentBlockParam.ofText(TextBlockParam.builder().text(userMessage).build())), type);
    }

    /** Content blocks let one message mix text with documents (PDFs) or images. */
    public <T> AiResult<T> structured(String systemPrompt, List<ContentBlockParam> content, Class<T> type) {
        long start = System.currentTimeMillis();

        StructuredMessageCreateParams<T> params = MessageCreateParams.builder()
                .model(props.model())
                .maxTokens(props.maxTokens())
                .system(systemPrompt)
                .addUserMessageOfContentBlockParams(content)
                .outputConfig(type)
                .build();

        var response = client.messages().create(params);

        if (response.stopReason().filter(StopReason.REFUSAL::equals).isPresent()) {
            throw new AiException("Claude declined this request.");
        }
        if (response.stopReason().filter(StopReason.MAX_TOKENS::equals).isPresent()) {
            throw new AiException("Response was cut off. Send less input per request or raise claude.max-tokens.");
        }

        T value = response.content().stream()
                .flatMap(block -> block.text().stream())
                .map(textBlock -> textBlock.text())
                .findFirst()
                .orElseThrow(() -> new AiException("Claude returned no structured output."));

        return new AiResult<>(value,
                response.usage().inputTokens(),
                response.usage().outputTokens(),
                System.currentTimeMillis() - start);
    }
}
