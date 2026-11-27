package com.example.weatherbot.service;

import com.example.weatherbot.model.ParsedQuery;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class WeatherServiceTest {

    private MockRestServiceServer mockServer;
    private WeatherService weatherService;

    @BeforeEach
    void setUp() {
        RestClient.Builder builder = RestClient.builder();
        mockServer = MockRestServiceServer.bindTo(builder).build();
        weatherService = new WeatherService(builder.build(), "test-api-key", "https://api.openweathermap.org");
    }

    @Test
    void fetchesAndFormatsCountryCapitalWeatherInUtf8() {
        mockServer.expect(requestTo("https://api.openweathermap.org/geo/1.0/direct?q=New%20Delhi%2CIN&limit=1&appid=test-api-key"))
                .andRespond(withSuccess("""
                        [{"name":"New Delhi","lat":28.6139,"lon":77.2090,"country":"IN","state":"Delhi"}]
                        """, MediaType.APPLICATION_JSON));

        mockServer.expect(requestTo("https://api.openweathermap.org/data/2.5/weather?lat=28.6139&lon=77.209&appid=test-api-key&units=metric"))
                .andRespond(withSuccess("""
                        {
                          "weather":[{"main":"Clear","description":"clear sky"}],
                          "main":{"temp":24.5,"feels_like":23.8,"pressure":1016,"humidity":42},
                          "wind":{"speed":2.5},
                          "name":"New Delhi",
                          "sys":{"country":"IN"}
                        }
                        """, MediaType.APPLICATION_JSON));

        String report = weatherService.fetchWeatherReport(new ParsedQuery("New Delhi,IN", true, "India"));

        assertThat(report)
                .contains("Weather Report for India (Capital: New Delhi, IN)")
                .contains("Condition   : Clear sky")
                .contains("Temperature : 24.5 °C")
                .contains("Wind Speed  : 9.0 km/h");

        mockServer.verify();
    }
}
