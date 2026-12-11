package com.thurein.codebase.service;

import com.thurein.codebase.client.LlmClient;
import com.thurein.codebase.dto.AskQuestionRequest;
import com.thurein.codebase.dto.ChatAnswerResponse;
import com.thurein.codebase.entity.CodeChunk;
import com.thurein.codebase.entity.CodeFile;
import com.thurein.codebase.entity.Conversation;
import com.thurein.codebase.entity.Repository;
import com.thurein.codebase.entity.RepositoryStatus;
import com.thurein.codebase.model.RetrievedChunk;
import com.thurein.codebase.repository.ChatMessageRepository;
import com.thurein.codebase.repository.ConversationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;

/**
 * Phase 1 Fix 6: only citations actually referenced by [n] markers in the
 * answer are returned; out-of-range markers are dropped; no markers at all
 * falls back to the full retrieved set.
 */
@ExtendWith(MockitoExtension.class)
class ChatServiceTest {

    @Mock
    private RepositoryService repositoryService;
    @Mock
    private RetrievalService retrievalService;
    @Mock
    private LlmClient llmClient;
    @Mock
    private ConversationRepository conversationRepository;
    @Mock
    private ChatMessageRepository chatMessageRepository;

    @InjectMocks
    private ChatService chatService;

    private Repository repository;
    private List<RetrievedChunk> retrieved;

    @BeforeEach
    void setUp() {
        repository = new Repository();
        repository.setId(1L);
        repository.setStatus(RepositoryStatus.READY);
        when(repositoryService.getRepositoryById(1L)).thenReturn(repository);

        Conversation conversation = new Conversation();
        conversation.setId(9L);
        conversation.setRepository(repository);
        when(conversationRepository.save(any(Conversation.class))).thenReturn(conversation);

        retrieved = new ArrayList<>();
        for (int i = 1; i <= 6; i++) {
            CodeFile file = new CodeFile();
            file.setPath("src/File" + i + ".java");
            CodeChunk chunk = new CodeChunk();
            chunk.setCodeFile(file);
            chunk.setStartLine(i * 10);
            chunk.setEndLine(i * 10 + 5);
            chunk.setContent("content of chunk " + i);
            retrieved.add(new RetrievedChunk(chunk, 1.0 - i * 0.1));
        }
        when(retrievalService.retrieve(any(), anyString(), anyInt())).thenReturn(retrieved);
        when(llmClient.isConfigured()).thenReturn(true);
    }

    @Test
    void answerCitingTwoAndFive_returnsExactlyThoseCitations() {
        when(llmClient.chat(anyString(), anyString()))
                .thenReturn("Authentication uses JWT [2] and passwords are hashed with BCrypt [5].");

        ChatAnswerResponse response = chatService.ask(1L,
                new AskQuestionRequest("How does authentication work?", null));

        assertEquals(2, response.citations().size());
        assertEquals("src/File2.java", response.citations().get(0).filePath());
        assertEquals("src/File5.java", response.citations().get(1).filePath());
    }

    @Test
    void outOfRangeMarker_isDroppedWithoutFailingAnswer() {
        when(llmClient.chat(anyString(), anyString()))
                .thenReturn("The entry point is here [1], and see also [9].");

        ChatAnswerResponse response = chatService.ask(1L,
                new AskQuestionRequest("Where is the entry point?", null));

        assertEquals(1, response.citations().size());
        assertEquals("src/File1.java", response.citations().get(0).filePath());
    }

    @Test
    void answerWithNoMarkers_fallsBackToAllRetrieved() {
        when(llmClient.chat(anyString(), anyString()))
                .thenReturn("This codebase handles authentication in the security package.");

        ChatAnswerResponse response = chatService.ask(1L,
                new AskQuestionRequest("How does authentication work?", null));

        assertEquals(6, response.citations().size());
    }

    @Test
    void duplicateMarkers_areDeduplicated() {
        when(llmClient.chat(anyString(), anyString()))
                .thenReturn("JWT is issued here [3] and validated here [3] as well [3].");

        ChatAnswerResponse response = chatService.ask(1L,
                new AskQuestionRequest("How does JWT work?", null));

        assertEquals(1, response.citations().size());
        assertTrue(response.answer().contains("[3]"));
    }
}
