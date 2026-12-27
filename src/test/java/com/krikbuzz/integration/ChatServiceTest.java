package com.krikbuzz.integration;

import com.krikbuzz.ai.LlmClient;
import com.krikbuzz.exception.ApiException;
import com.krikbuzz.repository.ChatMessageRepository;
import com.krikbuzz.security.AuthUser;
import com.krikbuzz.service.ChatService;
import com.krikbuzz.service.MatchQueryService;
import com.krikbuzz.ws.LiveFeed;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ChatServiceTest {
    @Mock ChatMessageRepository messages;
    @Mock MatchQueryService query;
    @Mock LlmClient llm;
    @Mock LiveFeed feed;
    @InjectMocks ChatService chat;

    @Test
    void messageRejectedByAiIsNotStored() {
        when(llm.generate(anyString(), anyString(), eq(false))).thenReturn(Optional.of("REJECT"));
        ApiException error = assertThrows(ApiException.class,
                () -> chat.post("demo", new AuthUser(1L, "fan", "FAN"), "subtle insult"));
        assertEquals(HttpStatus.UNPROCESSABLE_ENTITY, error.getStatus());
        verify(messages, never()).save(any());
    }
}
