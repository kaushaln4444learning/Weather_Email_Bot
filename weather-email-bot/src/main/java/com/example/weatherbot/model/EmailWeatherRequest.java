package com.example.weatherbot.model;

/**
 * Detached, immutable email payload extracted immediately while the IMAP folder is open
 * so weather lookups and SMTP replies execute asynchronously without holding IMAP connections.
 */
public record EmailWeatherRequest(
        String originalSubject,
        String recipient,
        String bodyText
) {
}
