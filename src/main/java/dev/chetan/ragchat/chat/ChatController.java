package dev.chetan.ragchat.chat;

import dev.chetan.ragchat.docs.Chunk;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.util.List;
import java.util.Map;

/**
 * Server-Sent Events endpoint. Events, in order:
 * {@code sources} (the retrieved chunks), many {@code token} events, then {@code done} or {@code error}.
 */
@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private static final Logger log = LoggerFactory.getLogger(ChatController.class);

    private final ChatService chat;

    public ChatController(ChatService chat) {
        this.chat = chat;
    }

    @GetMapping
    public SseEmitter ask(@RequestParam("q") String question) {
        if (question.isBlank() || question.length() > 2000) {
            throw new IllegalArgumentException("Question must be 1-2000 characters.");
        }
        SseEmitter emitter = new SseEmitter(120_000L);

        // Virtual threads (Java 21) make a blocking thread per stream cheap.
        Thread.ofVirtual().start(() -> {
            try {
                List<Chunk> sources = chat.retrieve(question);
                emitter.send(SseEmitter.event().name("sources").data(sources));
                if (sources.isEmpty()) {
                    emitter.send(SseEmitter.event().name("token")
                            .data(Map.of("t", "I couldn't find anything relevant in the loaded documents.")));
                } else {
                    chat.answer(question, sources, text -> {
                        try {
                            emitter.send(SseEmitter.event().name("token").data(Map.of("t", text)));
                        } catch (IOException e) {
                            throw new UncheckedIOException(e); // client went away: stop streaming
                        }
                    });
                }
                emitter.send(SseEmitter.event().name("done").data("{}"));
                emitter.complete();
            } catch (Exception e) {
                log.warn("Chat failed: {}", e.getMessage());
                try {
                    emitter.send(SseEmitter.event().name("error").data(Map.of("message", String.valueOf(e.getMessage()))));
                } catch (IOException ignored) {
                    // client disconnected
                }
                emitter.complete();
            }
        });
        return emitter;
    }
}
