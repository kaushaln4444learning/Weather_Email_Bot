package com.example.weatherbot.config;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.List;

/**
 * Validates required local environment variables on startup and logs actionable
 * setup instructions if any credential is missing or left as a placeholder.
 */
@Component
public class LocalConfigValidator implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(LocalConfigValidator.class);

    private final String gmailUsername;
    private final String gmailAppPassword;
    private final String openWeatherApiKey;
    private final long pollDelayMs;

    public LocalConfigValidator(
            @Value("${weatherbot.gmail.username:}") String gmailUsername,
            @Value("${spring.mail.password:}") String gmailAppPassword,
            @Value("${openweather.api-key:}") String openWeatherApiKey,
            @Value("${weatherbot.imap.poll-delay-ms:15000}") long pollDelayMs
    ) {
        this.gmailUsername = gmailUsername;
        this.gmailAppPassword = gmailAppPassword;
        this.openWeatherApiKey = openWeatherApiKey;
        this.pollDelayMs = pollDelayMs;
    }

    @Override
    public void run(ApplicationArguments args) {
        List<String> missing = new ArrayList<>();

        if (isBlankOrPlaceholder(gmailUsername, "your.bot@gmail.com", "yourbot@gmail.com")) {
            missing.add("GMAIL_USERNAME");
        }
        if (isBlankOrPlaceholder(gmailAppPassword, "abcdabcdabcdabcd", "your16charapppassword")) {
            missing.add("GMAIL_APP_PASSWORD");
        }
        if (isBlankOrPlaceholder(openWeatherApiKey, "your_openweathermap_api_key")) {
            missing.add("OPENWEATHER_API_KEY");
        }

        if (!missing.isEmpty()) {
            log.warn("Missing or placeholder configuration for: {}. "
                            + "Copy .env.example to .env (or export environment variables) and restart.",
                    String.join(", ", missing));
        } else {
            log.info("Weather Email Bot ready for '{}' (IMAP polling every {} ms).",
                    gmailUsername, pollDelayMs);
        }
    }

    private boolean isBlankOrPlaceholder(String value, String... placeholders) {
        if (value == null || value.isBlank()) {
            return true;
        }
        for (String placeholder : placeholders) {
            if (value.trim().equalsIgnoreCase(placeholder)) {
                return true;
            }
        }
        return false;
    }
}
