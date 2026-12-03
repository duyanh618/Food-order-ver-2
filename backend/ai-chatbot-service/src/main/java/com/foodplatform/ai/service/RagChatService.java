package com.foodplatform.ai.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.foodplatform.ai.client.ProductClient;
import com.foodplatform.ai.client.ProductKnowledgeItemDto;
import com.foodplatform.ai.dto.*;
import com.foodplatform.ai.entity.ChatMessage;
import com.foodplatform.ai.entity.ChatSession;
import com.foodplatform.ai.exception.ApiException;
import com.foodplatform.ai.rag.*;
import com.foodplatform.ai.repository.ChatMessageRepository;
import com.foodplatform.ai.repository.ChatSessionRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;
import jakarta.ws.rs.ProcessingException;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.config.inject.ConfigProperty;
import org.eclipse.microprofile.rest.client.inject.RestClient;
import org.jboss.logging.Logger;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.*;
import java.util.stream.Collectors;

@ApplicationScoped
public class RagChatService {

    private static final Logger LOG = Logger.getLogger(RagChatService.class);

    @Inject
    @RestClient
    ProductClient productClient;

    @Inject
    DocumentChunker documentChunker;

    @Inject
    EmbeddingService embeddingService;

    @Inject
    KnowledgeVectorStore vectorStore;

    @Inject
    QueryConstraintExtractor constraintExtractor;

    @Inject
    RagAnswerGenerator answerGenerator;

    @Inject
    ChatSessionRepository sessionRepository;

    @Inject
    ChatMessageRepository messageRepository;

    @Inject
    ObjectMapper objectMapper;

    @ConfigProperty(name = "app.ai.rag.embedding-dimension", defaultValue = "384")
    int embeddingDimension;

    @ConfigProperty(name = "app.ai.rag.top-k", defaultValue = "5")
    int topK;

    @ConfigProperty(name = "app.ai.rag.min-similarity", defaultValue = "0.12")
    double minSimilarity;

    @ConfigProperty(name = "app.ai.rag.auto-sync-on-empty-chat", defaultValue = "true")
    boolean autoSyncOnEmptyChat;

    @ConfigProperty(name = "app.ai.llm.provider", defaultValue = "openai")
    String llmProvider;

    public ReindexResponse reindexKnowledgeBase() {
        long startMs = System.currentTimeMillis();
        List<ProductKnowledgeItemDto> products;
        try {
            products = productClient.getKnowledgeDocuments();
        } catch (WebApplicationException | ProcessingException e) {
            LOG.error("Failed to fetch knowledge documents from product-service", e);
            throw new ApiException(Response.Status.BAD_GATEWAY,
                    "Không thể đồng bộ dữ liệu món ăn từ Product Service");
        }

        if (products == null) {
            products = List.of();
        }

        List<KnowledgeVectorStore.ChunkRecord> records = new ArrayList<>();
        int activeProductsCount = 0;

        for (ProductKnowledgeItemDto item : products) {
            if (!Boolean.TRUE.equals(item.getActive())) {
                continue;
            }
            activeProductsCount++;
            List<String> chunks = documentChunker.buildAndChunkProduct(item);
            for (int i = 0; i < chunks.size(); i++) {
                String chunkText = chunks.get(i);
                float[] embedding = embeddingService.embed(chunkText);

                KnowledgeVectorStore.ChunkRecord rec = new KnowledgeVectorStore.ChunkRecord();
                rec.productId = item.getProductId();
                rec.categoryId = item.getCategoryId() != null ? item.getCategoryId() : 0L;
                rec.categoryName = item.getCategoryName() != null ? item.getCategoryName() : "Khác";
                rec.productName = item.getName();
                rec.price = item.getPrice() != null ? item.getPrice() : BigDecimal.ZERO;
                rec.active = true;
                rec.featured = Boolean.TRUE.equals(item.getFeatured());
                rec.imageUrl = item.getImageUrl();
                rec.chunkIndex = i;
                rec.chunkText = chunkText;
                rec.metadataJson = buildMetadataJson(item, i);
                rec.embedding = embedding;
                records.add(rec);
            }
        }

        vectorStore.replaceAllChunks(records);
        long durationMs = System.currentTimeMillis() - startMs;

        ReindexResponse response = new ReindexResponse();
        response.setTotalProductsFetched(activeProductsCount);
        response.setTotalChunksIndexed(records.size());
        response.setEmbeddingDimension(embeddingDimension);
        response.setEmbeddingMode(embeddingService.getActiveEmbeddingMode());
        response.setDurationMs(durationMs);

        LOG.infof("Reindexed AI knowledge base: products=%d chunks=%d mode=%s duration=%dms",
                activeProductsCount, records.size(), response.getEmbeddingMode(), durationMs);
        return response;
    }

    @Transactional
    public ChatResponse chat(ChatRequest request, Long userId) {
        if (autoSyncOnEmptyChat && vectorStore.countChunks() == 0) {
            try {
                LOG.info("Knowledge store is empty on first chat; auto-syncing from product-service...");
                reindexKnowledgeBase();
            } catch (Exception e) {
                LOG.warn("Auto-sync skipped because product-service is unavailable: " + e.getMessage());
            }
        }

        ChatSession session = resolveOrCreateSession(request.getSessionId(), userId);
        List<ChatMessage> history = messageRepository.findBySessionId(session.getId());

        String userMessage = request.getMessage().trim();
        BigDecimal effectiveMaxPrice = constraintExtractor.extractMaxPrice(userMessage, request.getMaxPrice());

        float[] queryEmbedding = embeddingService.embed(userMessage);
        List<RetrievedChunk> rawMatches = vectorStore.searchSimilarActive(
                queryEmbedding, effectiveMaxPrice, request.getCategoryId(), topK
        );

        List<RetrievedChunk> filteredMatches = rawMatches.stream()
                .filter(c -> c.getSimilarityScore() >= minSimilarity)
                .collect(Collectors.toList());

        RagAnswerGenerator.GenerationResult generated = answerGenerator.generate(
                userMessage, effectiveMaxPrice, filteredMatches, history
        );

        List<RecommendedProductDto> sources = filteredMatches.stream()
                .map(this::toRecommendedDto)
                .collect(Collectors.toList());

        ChatMessage userTurn = new ChatMessage();
        userTurn.setSessionId(session.getId());
        userTurn.setRole("USER");
        userTurn.setContent(userMessage);
        messageRepository.persist(userTurn);

        ChatMessage assistantTurn = new ChatMessage();
        assistantTurn.setSessionId(session.getId());
        assistantTurn.setRole("ASSISTANT");
        assistantTurn.setContent(generated.answer());
        assistantTurn.setSourcesJson(toJsonQuietly(sources));
        messageRepository.persist(assistantTurn);

        sessionRepository.persist(session);

        ChatResponse response = new ChatResponse();
        response.setSessionId(session.getSessionCode());
        response.setAnswer(generated.answer());
        response.setSources(sources);
        response.setGrounded(!sources.isEmpty());
        response.setProviderMode(generated.providerMode());
        return response;
    }

    public List<ChatMessageDto> getSessionMessages(String sessionCode) {
        ChatSession session = sessionRepository.findBySessionCode(sessionCode)
                .orElseThrow(() -> new ApiException(Response.Status.NOT_FOUND,
                        "Không tìm thấy phiên hội thoại: " + sessionCode));
        return messageRepository.findBySessionId(session.getId()).stream()
                .map(m -> {
                    ChatMessageDto dto = new ChatMessageDto();
                    dto.setId(m.getId());
                    dto.setRole(m.getRole());
                    dto.setContent(m.getContent());
                    dto.setCreatedAt(m.getCreatedAt());
                    return dto;
                })
                .collect(Collectors.toList());
    }

    public AiHealthResponse getHealthSummary() {
        AiHealthResponse health = new AiHealthResponse();
        health.setStatus("UP");
        health.setService("ai-chatbot-service");
        health.setVectorStore(vectorStore.isPostgresPgvector() ? "postgresql-pgvector" : "in-memory-h2-test");
        health.setIndexedChunksCount(vectorStore.countChunks());
        health.setIndexedProductsCount(vectorStore.countDistinctProducts());
        health.setLlmProvider(llmProvider);
        health.setExternalApiKeyConfigured(answerGenerator.isExternalChatEnabled());
        return health;
    }

    private ChatSession resolveOrCreateSession(String requestedSessionCode, Long userId) {
        if (requestedSessionCode != null && !requestedSessionCode.isBlank()) {
            Optional<ChatSession> existing = sessionRepository.findBySessionCode(requestedSessionCode.trim());
            if (existing.isPresent()) {
                ChatSession s = existing.get();
                if (s.getUserId() == null && userId != null) {
                    s.setUserId(userId);
                }
                return s;
            }
        }
        ChatSession created = new ChatSession();
        created.setSessionCode(requestedSessionCode != null && !requestedSessionCode.isBlank()
                ? requestedSessionCode.trim()
                : "chat-" + UUID.randomUUID());
        created.setUserId(userId);
        sessionRepository.persist(created);
        return created;
    }

    private RecommendedProductDto toRecommendedDto(RetrievedChunk chunk) {
        RecommendedProductDto dto = new RecommendedProductDto();
        dto.setProductId(chunk.getProductId());
        dto.setCategoryId(chunk.getCategoryId());
        dto.setCategoryName(chunk.getCategoryName());
        dto.setProductName(chunk.getProductName());
        dto.setPrice(chunk.getPrice());
        dto.setImageUrl(chunk.getImageUrl());
        dto.setFeatured(chunk.getFeatured());
        double roundedScore = BigDecimal.valueOf(chunk.getSimilarityScore())
                .setScale(4, RoundingMode.HALF_UP)
                .doubleValue();
        dto.setSimilarityScore(roundedScore);
        return dto;
    }

    private String buildMetadataJson(ProductKnowledgeItemDto item, int chunkIndex) {
        Map<String, Object> meta = new LinkedHashMap<>();
        meta.put("productId", item.getProductId());
        meta.put("categoryId", item.getCategoryId());
        meta.put("categoryName", item.getCategoryName());
        meta.put("name", item.getName());
        meta.put("price", item.getPrice());
        meta.put("active", item.getActive());
        meta.put("featured", item.getFeatured());
        meta.put("chunkIndex", chunkIndex);
        return toJsonQuietly(meta);
    }

    private String toJsonQuietly(Object obj) {
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (JsonProcessingException e) {
            return "[]";
        }
    }
}
