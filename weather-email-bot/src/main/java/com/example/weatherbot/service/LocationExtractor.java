package com.example.weatherbot.service;

import com.example.weatherbot.model.ParsedQuery;

import java.util.Optional;

/**
 * Strategy interface for extracting a normalized weather location query from an unstructured email body.
 */
public interface LocationExtractor {

    /**
     * Parses the plain-text email body and returns a {@link ParsedQuery} if a location can be identified.
     *
     * @param emailBody raw plain-text content extracted from the incoming email
     * @return extracted query, or {@link Optional#empty()} when no location can be determined
     */
    Optional<ParsedQuery> extract(String emailBody);
}
