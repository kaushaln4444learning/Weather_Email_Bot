package com.example.weatherbot.model;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.List;

/**
 * Response payload from OpenWeatherMap Current Weather API (/data/2.5/weather?units=metric).
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public record WeatherResponse(
        List<WeatherCondition> weather,
        MainMetrics main,
        Wind wind,
        String name,
        Sys sys
) {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record WeatherCondition(
            String main,
            String description
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record MainMetrics(
            double temp,
            @JsonProperty("feels_like") double feelsLike,
            int pressure,
            int humidity
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Wind(
            double speed
    ) {
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record Sys(
            String country
    ) {
    }
}
