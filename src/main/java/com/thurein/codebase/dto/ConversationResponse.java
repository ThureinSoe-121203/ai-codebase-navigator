package com.thurein.codebase.dto;

import com.thurein.codebase.entity.Conversation;
import com.thurein.codebase.entity.MessageRole;

import java.time.LocalDateTime;
import java.util.List;

public record ConversationResponse(
        Long id,
        Long repositoryId,
        String title,
        List<MessageItem> messages
) {
    public record MessageItem(
            MessageRole role,
            String content,
            LocalDateTime createdAt
    ) {
    }

    public static ConversationResponse from(Conversation conversation) {
        List<MessageItem> items = conversation.getMessages().stream()
                .map(m -> new MessageItem(m.getRole(), m.getContent(), m.getCreatedAt()))
                .toList();
        return new ConversationResponse(
                conversation.getId(),
                conversation.getRepository().getId(),
                conversation.getTitle(),
                items);
    }
}
