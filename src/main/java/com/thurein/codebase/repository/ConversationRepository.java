package com.thurein.codebase.repository;

import com.thurein.codebase.entity.Conversation;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;

import java.util.Optional;

public interface ConversationRepository extends JpaRepository<Conversation, Long> {

    @EntityGraph(attributePaths = "messages")
    Optional<Conversation> findWithMessagesById(Long id);

    @Modifying
    void deleteByRepositoryId(Long repositoryId);
}
