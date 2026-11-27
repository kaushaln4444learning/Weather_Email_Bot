package com.example.weatherbot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Response item from OpenWeatherMap Direct Geocoding API (/geo/1.0/direct).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record GeoLocation(
        String name,
        double lat,
        double lon,
        String country,
        String state
) {
}
