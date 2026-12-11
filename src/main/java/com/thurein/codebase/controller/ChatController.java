package com.thurein.codebase.controller;

import com.thurein.codebase.dto.AskQuestionRequest;
import com.thurein.codebase.dto.ChatAnswerResponse;
import com.thurein.codebase.dto.ConversationResponse;
import com.thurein.codebase.service.ChatService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

@RestController
public class ChatController {

    private final ChatService chatService;

    public ChatController(ChatService chatService) {
        this.chatService = chatService;
    }

    @PostMapping("/api/repositories/{id}/questions")
    public ChatAnswerResponse ask(@PathVariable Long id,
                                  @Valid @RequestBody AskQuestionRequest request) {
        return chatService.ask(id, request);
    }

    @GetMapping("/api/conversations/{id}")
    public ConversationResponse getConversation(@PathVariable Long id) {
        return ConversationResponse.from(chatService.getConversation(id));
    }
}
