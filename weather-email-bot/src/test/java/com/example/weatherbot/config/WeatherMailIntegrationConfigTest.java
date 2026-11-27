package com.example.weatherbot.config;

import jakarta.mail.Session;
import jakarta.mail.internet.MimeBodyPart;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.internet.MimeMultipart;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.assertj.core.api.Assertions.assertThat;

class WeatherMailIntegrationConfigTest {

    @Test
    void extractsPlainTextFromNestedMultipartMessage() throws Exception {
        Session session = Session.getInstance(new Properties());
        MimeMessage message = new MimeMessage(session);

        MimeBodyPart plainPart = new MimeBodyPart();
        plainPart.setText("What is temperature of Lucknow?", "UTF-8", "plain");

        MimeBodyPart htmlPart = new MimeBodyPart();
        htmlPart.setContent("<p>What is temperature of Lucknow?</p>", "text/html; charset=UTF-8");

        MimeMultipart alternative = new MimeMultipart("alternative");
        alternative.addBodyPart(plainPart);
        alternative.addBodyPart(htmlPart);

        MimeBodyPart wrapper = new MimeBodyPart();
        wrapper.setContent(alternative);

        MimeMultipart mixed = new MimeMultipart("mixed");
        mixed.addBodyPart(wrapper);
        message.setContent(mixed);
        message.saveChanges();

        String extracted = WeatherMailIntegrationConfig.extractPlainText(message);

        assertThat(extracted).isEqualTo("What is temperature of Lucknow?");
    }

    @Test
    void normalizesUnencodedAtSignInImapUrl() {
        String raw = "imaps://bot.user@gmail.com:secretpass@imap.gmail.com:993/INBOX";

        String normalized = WeatherMailIntegrationConfig.normalizeImapUrl(raw);

        assertThat(normalized).isEqualTo("imaps://bot.user%40gmail.com:secretpass@imap.gmail.com:993/INBOX");
    }
}
