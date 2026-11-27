package com.example.weatherbot;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Bean;
import org.springframework.integration.config.EnableIntegration;
import org.springframework.web.client.RestClient;

@SpringBootApplication
@EnableIntegration
public class WeatherEmailBotApplication {

    public static void main(String[] args) {
        SpringApplication.run(WeatherEmailBotApplication.class, args);
    }

    @Bean
    RestClient openWeatherRestClient(RestClient.Builder builder) {
        return builder.build();
    }
}
