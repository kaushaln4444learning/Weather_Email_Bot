package com.example.weatherbot.model;

/**
 * Structured representation of a user's weather location query extracted from an email body.
 *
 * @param apiQuery    Query string passed to OpenWeatherMap Direct Geocoding API (e.g., "Lucknow" or "New Delhi,IN").
 * @param isCountry   True if the user originally asked for a country and we resolved it to its capital city.
 * @param displayName Human-readable name used in the reply (e.g., "India" when isCountry=true, or "Lucknow").
 */
public record ParsedQuery(
        String apiQuery,
        boolean isCountry,
        String displayName
) {
}
