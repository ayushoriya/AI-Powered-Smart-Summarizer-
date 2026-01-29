package com.research.assistant.Service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.research.assistant.enity.ResearchHistory;
import com.research.assistant.enity.ResearchRequest;
import com.research.assistant.config.GeminiConfig;
import com.research.assistant.gemini.GeminiResponse;
import com.research.assistant.repository.ResearchRepository;
import org.springframework.cache.annotation.Cacheable; // ✅ Correct Import for caching
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Service
public class ResearchService {

    private final GeminiConfig geminiConfig;
    private final ResearchRepository researchRepository; // ✅ Added Repository
    private final WebClient webClient;
    private final ObjectMapper objectMapper;

    // ✅ Updated Constructor to include ResearchRepository
    public ResearchService(WebClient.Builder webClientBuilder,
                           ObjectMapper objectMapper,
                           GeminiConfig geminiConfig,
                           ResearchRepository researchRepository) {
        this.webClient = webClientBuilder.build();
        this.objectMapper = objectMapper;
        this.geminiConfig = geminiConfig;
        this.researchRepository = researchRepository;
    }

    // This annotation handles the in-memory cache
    @Cacheable(value = "summaries", key = "#request.content + #request.operation")
    public String processContent(ResearchRequest request) {

        // 1. DATABASE CHECK: Do we have this in MySQL?
        Optional<ResearchHistory> existing = researchRepository.findByOriginalContentAndOperation(
                request.getContent(), request.getOperation());

        if (existing.isPresent()) {
            System.out.println("DEBUG: Found in Database! Returning saved result.");
            return existing.get().getAiResponse();
        }

        // 2. API CALL: If not found, call Gemini
        String prompt = buildPrompt(request);

        Map<String, Object> requestBody = Map.of(
                "contents", new Object[] {
                        Map.of("parts", new Object[]{
                                Map.of("text", prompt)
                        })
                }
        );

        String finalUrl = geminiConfig.getUrl() + "?key=" + geminiConfig.getKey();

        String response = webClient.post()
                .uri(finalUrl)
                .bodyValue(requestBody)
                .retrieve()
                .bodyToMono(String.class)
                .block();

        String finalResult = extractTextFromResponse(response);

        // 3. SAVE: Store the new result in MySQL
        // (Only save if it's a valid response)
        if (!finalResult.startsWith("Error")) {
            ResearchHistory history = new ResearchHistory();
            history.setOriginalContent(request.getContent());
            history.setOperation(request.getOperation());
            history.setAiResponse(finalResult);
            history.setTimestamp(LocalDateTime.now());
            researchRepository.save(history);
        }

        return finalResult;
    }

    private String extractTextFromResponse(String response) {
        try {
            GeminiResponse geminiResponse = objectMapper.readValue(response, GeminiResponse.class);
            if (geminiResponse.getCandidates() != null && !geminiResponse.getCandidates().isEmpty()) {
                GeminiResponse.Candidate firstCandidate = geminiResponse.getCandidates().get(0);
                if (firstCandidate.getContent() != null &&
                        firstCandidate.getContent().getParts() != null &&
                        !firstCandidate.getContent().getParts().isEmpty()) {
                    return firstCandidate.getContent().getParts().get(0).getText();
                }
            }
            return "No content found in response";
        } catch (Exception e) {
            return "Error Parsing Response: " + e.getMessage();
        }
    }

    private String buildPrompt(ResearchRequest request) {
        StringBuilder prompt = new StringBuilder();
        switch (request.getOperation()) {
            case "summarize":
                prompt.append("Provide a clear and concise summary of the following text in a few sentences:\n\n");
                break;
            case "suggest":
                prompt.append("Based on the following content: suggest related topics and further reading. Format the response with clear headings and bullet points:\n\n");
                break;
            default:
                throw new IllegalArgumentException("Unknown Operation: " + request.getOperation());
        }
        prompt.append(request.getContent());
        return prompt.toString();
    }


    public List<ResearchHistory> getResearchHistory() {
        // This uses the built-in JPA method to get EVERYTHING from the table
        return researchRepository.findTop5ByOrderByTimestampDesc();
    }

    // Internal Config for Jackson 2 compatibility
    @Configuration
    static class JacksonConfig {
        @Bean
        @Primary
        public ObjectMapper objectMapper() {
            return new ObjectMapper();
        }
    }
}