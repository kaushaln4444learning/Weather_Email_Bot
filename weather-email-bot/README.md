# Weather Email Bot (Java 21 / Spring Boot 3)

Automated Gmail IMAP responder that polls unread emails with exact subject `Find weather Details`, parses city or country requests, queries OpenWeatherMap Geocoding + Current Weather APIs, and replies in UTF-8 plain text.

## Prerequisites (Local Machine)

- **JDK 21** (`java -version` should report 21+)
- **Apache Maven 3.9+** (`mvn -version`) — or open `pom.xml` directly in IntelliJ IDEA / VS Code
- A **Gmail** account with 2-Step Verification and an **App Password**
- An **OpenWeatherMap API key** (`https://home.openweathermap.org/api_keys`)

## 1. Gmail App Password Setup

1. Enable **2-Step Verification** on your Google Account (`myaccount.google.com/security`).
2. Open **App passwords** (`myaccount.google.com/apppasswords` or search "App passwords" in Google Account settings).
3. Create an app named `Weather Email Bot` and copy the 16-character App Password (without spaces).
4. In Gmail web settings (**Settings → See all settings → Forwarding and POP/IMAP**), confirm **Enable IMAP** is selected.

## 2. Configure Local Environment (`.env`)

In the `weather-email-bot` directory, copy `.env.example` to `.env`:

**macOS / Linux:**
```bash
cp .env.example .env
```

**Windows (PowerShell):**
```powershell
Copy-Item .env.example .env
```

Edit `.env` with your real credentials:
```properties
GMAIL_USERNAME=your.bot@gmail.com
GMAIL_USERNAME_ENCODED=your.bot%40gmail.com
GMAIL_APP_PASSWORD=abcdabcdabcdabcd
OPENWEATHER_API_KEY=your_openweathermap_api_key
IMAP_POLL_DELAY_MS=15000
```

Spring Boot automatically imports `.env` via `spring.config.import: optional:file:.env[.properties]` in `application.yml`, so both terminal runs and IDE run configurations pick up your local `.env` automatically.

## 3. Verify Tests & Run Locally

Run all unit tests (no live Gmail/OpenWeatherMap credentials needed):
```bash
mvn test
```

Start the application in default mode (`RuleBasedLocationExtractor`, zero external AI calls):
```bash
mvn spring-boot:run
```

Optional Spring AI mode (`AiLocationExtractor`):
```bash
# Set OPENAI_API_KEY in .env first
mvn spring-boot:run -Dspring-boot.run.profiles=ai
```
