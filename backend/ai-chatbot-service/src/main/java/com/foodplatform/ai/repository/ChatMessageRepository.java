package com.foodplatform.ai.repository;

import com.foodplatform.ai.entity.ChatMessage;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import io.quarkus.panache.common.Sort;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.List;

@ApplicationScoped
public class ChatMessageRepository implements PanacheRepository<ChatMessage> {

    public List<ChatMessage> findBySessionId(Long sessionId) {
        return list("sessionId = ?1", Sort.by("createdAt").ascending().and("id").ascending(), sessionId);
    }
}
