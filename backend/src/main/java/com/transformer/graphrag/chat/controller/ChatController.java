package com.transformer.graphrag.chat.controller;

import com.transformer.graphrag.auth.JwtInterceptor;
import com.transformer.graphrag.chat.dto.ChatChunk;
import com.transformer.graphrag.chat.dto.ChatRequest;
import com.transformer.graphrag.chat.service.ChatService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.servlet.mvc.method.annotation.SseEmitter;

import java.io.IOException;
import java.io.UncheckedIOException;

@RestController
@RequestMapping("/api/chat")
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping(produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public SseEmitter chat(@Valid @RequestBody ChatRequest request, HttpServletRequest httpServletRequest) {
        SseEmitter emitter = new SseEmitter(0L);
        emitter.onTimeout(emitter::complete);
        Long userId = resolveUserId(httpServletRequest);

        chatService.streamChat(request, userId)
                .subscribe(
                        chunk -> sendChunk(emitter, chunk),
                        error -> emitter.completeWithError(unwrap(error)),
                        emitter::complete
                );

        return emitter;
    }

    private Long resolveUserId(HttpServletRequest request) {
        Object attribute = request.getAttribute(JwtInterceptor.REQUEST_USER_ID);
        if (attribute == null) {
            return null;
        }
        return Long.valueOf(String.valueOf(attribute));
    }

    private void sendChunk(SseEmitter emitter, ChatChunk chunk) {
        try {
            emitter.send(SseEmitter.event()
                    .name(chunk.type())
                    .data(chunk));
        } catch (IOException ex) {
            throw new UncheckedIOException(ex);
        }
    }

    private Throwable unwrap(Throwable error) {
        if (error instanceof UncheckedIOException uncheckedIOException) {
            return uncheckedIOException.getCause();
        }
        return error;
    }
}
