package com.example.weatherbot.service;

import com.example.weatherbot.model.GeoLocation;
import com.example.weatherbot.model.ParsedQuery;
import com.example.weatherbot.model.WeatherResponse;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.util.Locale;
import java.util.Optional;

/**
 * Queries OpenWeatherMap Direct Geocoding API followed by Current Weather API (metric units)
 * and formats polite, UTF-8 ready weather report replies.
 */
@Service
public class WeatherService {

    private static final Logger log = LoggerFactory.getLogger(WeatherService.class);

    private final RestClient restClient;
    private final String apiKey;
    private final String baseUrl;

    public WeatherService(
            RestClient restClient,
            @Value("${openweather.api-key}") String apiKey,
            @Value("${openweather.base-url:https://api.openweathermap.org}") String baseUrl
    ) {
        this.restClient = restClient;
        this.apiKey = apiKey;
        this.baseUrl = baseUrl.endsWith("/") ? baseUrl.substring(0, baseUrl.length() - 1) : baseUrl;
    }

    /**
     * Resolves coordinates via /geo/1.0/direct, fetches weather via /data/2.5/weather,
     * and returns a formatted email reply.
     */
    public String fetchWeatherReport(ParsedQuery query) {
        if (query == null || query.apiQuery() == null || query.apiQuery().isBlank()) {
            return buildClarificationReply();
        }

        Optional<GeoLocation> geoOpt = geocode(query.apiQuery());
        if (geoOpt.isEmpty()) {
            return buildLocationNotFoundReply(query.displayName());
        }

        GeoLocation geo = geoOpt.get();
        Optional<WeatherResponse> weatherOpt = fetchCurrentWeather(geo.lat(), geo.lon());
        if (weatherOpt.isEmpty()) {
            return buildUpstreamErrorReply(query.displayName());
        }

        return formatWeatherReply(query, geo, weatherOpt.get());
    }

    public Optional<GeoLocation> geocode(String apiQuery) {
        try {
            GeoLocation[] results = restClient.get()
                    .uri(baseUrl + "/geo/1.0/direct?q={q}&limit=1&appid={appid}", apiQuery, apiKey)
                    .retrieve()
                    .body(GeoLocation[].class);

            if (results == null || results.length == 0) {
                log.info("No geocoding match found for query '{}'", apiQuery);
                return Optional.empty();
            }
            return Optional.of(results[0]);
        } catch (RestClientException ex) {
            log.error("OpenWeatherMap geocoding request failed for '{}': {}", apiQuery, ex.getMessage());
            return Optional.empty();
        }
    }

    public Optional<WeatherResponse> fetchCurrentWeather(double lat, double lon) {
        try {
            WeatherResponse response = restClient.get()
                    .uri(baseUrl + "/data/2.5/weather?lat={lat}&lon={lon}&appid={appid}&units=metric", lat, lon, apiKey)
                    .retrieve()
                    .body(WeatherResponse.class);

            return Optional.ofNullable(response);
        } catch (RestClientException ex) {
            log.error("OpenWeatherMap current weather request failed for ({}, {}): {}", lat, lon, ex.getMessage());
            return Optional.empty();
        }
    }

    public String formatWeatherReply(ParsedQuery query, GeoLocation geo, WeatherResponse weather) {
        String city = (geo.name() != null && !geo.name().isBlank()) ? geo.name() : weather.name();
        String countryCode = (geo.country() != null && !geo.country().isBlank())
                ? geo.country()
                : (weather.sys() != null ? weather.sys().country() : "");

        String cityWithCountry = (countryCode != null && !countryCode.isBlank())
                ? city + ", " + countryCode
                : city;

        String heading = query.isCountry()
                ? String.format("Weather Report for %s (Capital: %s)", query.displayName(), cityWithCountry)
                : String.format("Weather Report for %s", cityWithCountry);

        String condition = "N/A";
        if (weather.weather() != null && !weather.weather().isEmpty()) {
            String desc = weather.weather().getFirst().description();
            if (desc != null && !desc.isBlank()) {
                condition = Character.toUpperCase(desc.charAt(0)) + desc.substring(1);
            }
        }

        double temp = weather.main() != null ? weather.main().temp() : 0.0;
        double feelsLike = weather.main() != null ? weather.main().feelsLike() : 0.0;
        int humidity = weather.main() != null ? weather.main().humidity() : 0;
        int pressure = weather.main() != null ? weather.main().pressure() : 0;
        double windKmh = weather.wind() != null ? weather.wind().speed() * 3.6 : 0.0;

        String countryNote = query.isCountry()
                ? String.format("%nNote: You requested weather for %s, so conditions for its capital city (%s) are shown.%n",
                        query.displayName(), cityWithCountry)
                : "\n";

        return String.format(Locale.ENGLISH, """
                Hello,

                Here is the current weather update you requested:

                %s
                %s
                Condition   : %s
                Temperature : %.1f °C
                Feels Like  : %.1f °C
                Humidity    : %d%%
                Pressure    : %d hPa
                Wind Speed  : %.1f km/h
                Coordinates : %.4f, %.4f
                %s
                Best regards,
                Weather Notification Service
                """,
                heading,
                "-".repeat(heading.length()),
                condition,
                temp,
                feelsLike,
                humidity,
                pressure,
                windKmh,
                geo.lat(),
                geo.lon(),
                countryNote
        ).stripTrailing() + "\n";
    }

    public String buildClarificationReply() {
        return """
                Hello,

                Thank you for your message. I could not identify a city or country name in your email.

                Please reply with a city or country name (for example: "Lucknow", "City: Tokyo", or "What is temperature of India?") and I will send back the latest weather report.

                Best regards,
                Weather Notification Service
                """;
    }

    public String buildLocationNotFoundReply(String requestedLocation) {
        return String.format("""
                Hello,

                I could not find weather data for "%s".

                Please check the spelling or include the country code (for example: "Lucknow, IN" or "London, GB") and try again.

                Best regards,
                Weather Notification Service
                """, requestedLocation);
    }

    public String buildUpstreamErrorReply(String requestedLocation) {
        return String.format("""
                Hello,

                I found "%s", but the live weather service is temporarily unavailable. Please try again in a few minutes.

                Best regards,
                Weather Notification Service
                """, requestedLocation);
    }
}
