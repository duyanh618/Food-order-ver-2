package com.foodplatform.ai.repository;

import com.foodplatform.ai.entity.ChatSession;
import io.quarkus.hibernate.orm.panache.PanacheRepository;
import jakarta.enterprise.context.ApplicationScoped;

import java.util.Optional;

@ApplicationScoped
public class ChatSessionRepository implements PanacheRepository<ChatSession> {

    public Optional<ChatSession> findBySessionCode(String sessionCode) {
        return find("sessionCode", sessionCode).firstResultOptional();
    }
}
