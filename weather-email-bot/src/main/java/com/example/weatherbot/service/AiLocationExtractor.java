package com.example.weatherbot.service;

import com.example.weatherbot.model.ParsedQuery;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.client.ChatClient;
import org.springframework.context.annotation.Profile;
import org.springframework.stereotype.Service;

import java.util.Optional;

/**
 * Optional Spring AI-backed location extractor activated via {@code -Dspring.profiles.active=ai}.
 * Uses {@link ChatClient} structured output to extract location intent from free-form emails.
 */
@Service
@Profile("ai")
public class AiLocationExtractor implements LocationExtractor {

    private static final Logger log = LoggerFactory.getLogger(AiLocationExtractor.class);

    private static final String SYSTEM_PROMPT = """
            You extract a geographic location for a weather lookup from an incoming email body.
            Ignore greetings, polite filler, and email signatures.
            Rules:
            1. If the user asks for a city (e.g. "Lucknow", "Tokyo", "London, UK"), set:
               - apiQuery: the city name (optionally with ISO 3166-1 alpha-2 country code, e.g. "Lucknow" or "London,GB")
               - isCountry: false
               - displayName: clean city name (e.g. "Lucknow")
            2. If the user asks for a country (e.g. "India", "Japan", "France"), resolve it to its capital city and set:
               - apiQuery: "<Capital>,<ISO2>" (e.g. "New Delhi,IN", "Tokyo,JP", "Paris,FR")
               - isCountry: true
               - displayName: the country name (e.g. "India")
            3. If no geographic location can be identified, return apiQuery as an empty string "".
            """;

    private final ChatClient chatClient;

    public AiLocationExtractor(ChatClient.Builder chatClientBuilder) {
        this.chatClient = chatClientBuilder.build();
    }

    @Override
    public Optional<ParsedQuery> extract(String emailBody) {
        if (emailBody == null || emailBody.isBlank()) {
            return Optional.empty();
        }

        try {
            ParsedQuery result = chatClient.prompt()
                    .system(SYSTEM_PROMPT)
                    .user(emailBody)
                    .call()
                    .entity(ParsedQuery.class);

            if (result == null || result.apiQuery() == null || result.apiQuery().isBlank()) {
                return Optional.empty();
            }

            String display = (result.displayName() == null || result.displayName().isBlank())
                    ? result.apiQuery()
                    : result.displayName().trim();

            return Optional.of(new ParsedQuery(result.apiQuery().trim(), result.isCountry(), display));
        } catch (Exception ex) {
            log.warn("AI location extraction failed: {}", ex.getMessage());
            return Optional.empty();
        }
    }
}
