package com.example.weatherbot.service;

import com.example.weatherbot.model.ParsedQuery;
import org.junit.jupiter.api.Test;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

class RuleBasedLocationExtractorTest {

    private final RuleBasedLocationExtractor extractor = new RuleBasedLocationExtractor();

    @Test
    void extractsBareCityName() {
        Optional<ParsedQuery> result = extractor.extract("Lucknow");

        assertThat(result).contains(new ParsedQuery("Lucknow", false, "Lucknow"));
    }

    @Test
    void extractsKeyValueLine() {
        Optional<ParsedQuery> result = extractor.extract("Hello,\nCity: Lucknow\nThanks,\nRohan");

        assertThat(result).contains(new ParsedQuery("Lucknow", false, "Lucknow"));
    }

    @Test
    void extractsNaturalLanguageCityQuestion() {
        Optional<ParsedQuery> result = extractor.extract("what is temperature of Lucknow.");

        assertThat(result).contains(new ParsedQuery("Lucknow", false, "Lucknow"));
    }

    @Test
    void resolvesCountryToCapitalCity() {
        Optional<ParsedQuery> result = extractor.extract("Hi team,\nWhat is temperature of India?\nBest regards,\nAsha");

        assertThat(result).contains(new ParsedQuery("New Delhi,IN", true, "India"));
    }

    @Test
    void returnsEmptyForBlankBody() {
        assertThat(extractor.extract("   \n  ")).isEmpty();
    }
}
