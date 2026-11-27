import pomXml from '../../weather-email-bot/pom.xml?raw';
import envExample from '../../weather-email-bot/.env.example?raw';
import gitIgnore from '../../weather-email-bot/.gitignore?raw';
import applicationYml from '../../weather-email-bot/src/main/resources/application.yml?raw';
import appJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/WeatherEmailBotApplication.java?raw';
import localValidatorJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/config/LocalConfigValidator.java?raw';
import mailConfigJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/config/WeatherMailIntegrationConfig.java?raw';
import locationExtractorJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/service/LocationExtractor.java?raw';
import ruleBasedExtractorJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/service/RuleBasedLocationExtractor.java?raw';
import aiExtractorJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/service/AiLocationExtractor.java?raw';
import weatherServiceJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/service/WeatherService.java?raw';
import parsedQueryJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/model/ParsedQuery.java?raw';
import emailWeatherRequestJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/model/EmailWeatherRequest.java?raw';
import geoLocationJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/model/GeoLocation.java?raw';
import weatherResponseJava from '../../weather-email-bot/src/main/java/com/example/weatherbot/model/WeatherResponse.java?raw';
import extractorTestJava from '../../weather-email-bot/src/test/java/com/example/weatherbot/service/RuleBasedLocationExtractorTest.java?raw';
import weatherServiceTestJava from '../../weather-email-bot/src/test/java/com/example/weatherbot/service/WeatherServiceTest.java?raw';
import mailConfigTestJava from '../../weather-email-bot/src/test/java/com/example/weatherbot/config/WeatherMailIntegrationConfigTest.java?raw';
import readmeMd from '../../weather-email-bot/README.md?raw';

export interface ProjectFile {
  id: string;
  name: string;
  path: string;
  category: 'Build & Config' | 'Integration' | 'Services' | 'Models' | 'Tests & Docs';
  language: 'xml' | 'yaml' | 'java' | 'markdown' | 'properties';
  summary: string;
  content: string;
}

export const PROJECT_FILES: ProjectFile[] = [
  {
    id: 'pom',
    name: 'pom.xml',
    path: 'pom.xml',
    category: 'Build & Config',
    language: 'xml',
    summary: 'Maven build configuration for Java 21, Spring Boot 3.4.3, Mail, Integration Mail, Web, and Spring AI 1.0.',
    content: pomXml,
  },
  {
    id: 'application-yml',
    name: 'application.yml',
    path: 'src/main/resources/application.yml',
    category: 'Build & Config',
    language: 'yaml',
    summary: 'Externalized Gmail IMAP/SMTP, OpenWeatherMap, optional .env import, and profile-gated Spring AI config.',
    content: applicationYml,
  },
  {
    id: 'env-example',
    name: '.env.example',
    path: '.env.example',
    category: 'Build & Config',
    language: 'properties',
    summary: 'Local environment template; copy to .env so Spring Boot loads credentials automatically.',
    content: envExample,
  },
  {
    id: 'gitignore',
    name: '.gitignore',
    path: '.gitignore',
    category: 'Build & Config',
    language: 'properties',
    summary: 'Excludes .env secrets, Maven target/, and IDE files from version control.',
    content: gitIgnore,
  },
  {
    id: 'app-java',
    name: 'WeatherEmailBotApplication.java',
    path: 'src/main/java/com/example/weatherbot/WeatherEmailBotApplication.java',
    category: 'Build & Config',
    language: 'java',
    summary: 'Spring Boot entry point with @EnableIntegration and RestClient bean.',
    content: appJava,
  },
  {
    id: 'mail-config',
    name: 'WeatherMailIntegrationConfig.java',
    path: 'src/main/java/com/example/weatherbot/config/WeatherMailIntegrationConfig.java',
    category: 'Integration',
    language: 'java',
    summary: 'IMAP polling IntegrationFlow, eager MIME materialization, async reply pool, UTF-8 reply, and SEEN flag handling.',
    content: mailConfigJava,
  },
  {
    id: 'local-validator',
    name: 'LocalConfigValidator.java',
    path: 'src/main/java/com/example/weatherbot/config/LocalConfigValidator.java',
    category: 'Integration',
    language: 'java',
    summary: 'Startup check verifying local .env credentials and logging actionable setup guidance.',
    content: localValidatorJava,
  },
  {
    id: 'location-extractor',
    name: 'LocationExtractor.java',
    path: 'src/main/java/com/example/weatherbot/service/LocationExtractor.java',
    category: 'Services',
    language: 'java',
    summary: 'Pluggable strategy interface returning Optional<ParsedQuery> from plain-text email bodies.',
    content: locationExtractorJava,
  },
  {
    id: 'rule-based-extractor',
    name: 'RuleBasedLocationExtractor.java',
    path: 'src/main/java/com/example/weatherbot/service/RuleBasedLocationExtractor.java',
    category: 'Services',
    language: 'java',
    summary: 'Default zero-AI extractor using regex, greeting/signature stripping, Locale ISO lookup, and capital mapping.',
    content: ruleBasedExtractorJava,
  },
  {
    id: 'ai-extractor',
    name: 'AiLocationExtractor.java',
    path: 'src/main/java/com/example/weatherbot/service/AiLocationExtractor.java',
    category: 'Services',
    language: 'java',
    summary: 'Optional @Profile("ai") extractor using Spring AI ChatClient structured output to populate ParsedQuery.',
    content: aiExtractorJava,
  },
  {
    id: 'weather-service',
    name: 'WeatherService.java',
    path: 'src/main/java/com/example/weatherbot/service/WeatherService.java',
    category: 'Services',
    language: 'java',
    summary: 'Two-step OpenWeatherMap Geocoding + Current Weather client with UTF-8 reply formatting and fallbacks.',
    content: weatherServiceJava,
  },
  {
    id: 'parsed-query',
    name: 'ParsedQuery.java',
    path: 'src/main/java/com/example/weatherbot/model/ParsedQuery.java',
    category: 'Models',
    language: 'java',
    summary: 'Immutable Java record carrying apiQuery, isCountry flag, and displayName.',
    content: parsedQueryJava,
  },
  {
    id: 'email-weather-request',
    name: 'EmailWeatherRequest.java',
    path: 'src/main/java/com/example/weatherbot/model/EmailWeatherRequest.java',
    category: 'Models',
    language: 'java',
    summary: 'Detached immutable record holding subject, recipient, and plain-text body for async reply workers.',
    content: emailWeatherRequestJava,
  },
  {
    id: 'geo-location',
    name: 'GeoLocation.java',
    path: 'src/main/java/com/example/weatherbot/model/GeoLocation.java',
    category: 'Models',
    language: 'java',
    summary: 'Java record DTO for /geo/1.0/direct geocoding responses.',
    content: geoLocationJava,
  },
  {
    id: 'weather-response',
    name: 'WeatherResponse.java',
    path: 'src/main/java/com/example/weatherbot/model/WeatherResponse.java',
    category: 'Models',
    language: 'java',
    summary: 'Nested Java record DTOs for /data/2.5/weather?units=metric JSON responses.',
    content: weatherResponseJava,
  },
  {
    id: 'extractor-test',
    name: 'RuleBasedLocationExtractorTest.java',
    path: 'src/test/java/com/example/weatherbot/service/RuleBasedLocationExtractorTest.java',
    category: 'Tests & Docs',
    language: 'java',
    summary: 'JUnit 5 + AssertJ test suite covering bare cities, key-value lines, natural questions, and country resolution.',
    content: extractorTestJava,
  },
  {
    id: 'weather-service-test',
    name: 'WeatherServiceTest.java',
    path: 'src/test/java/com/example/weatherbot/service/WeatherServiceTest.java',
    category: 'Tests & Docs',
    language: 'java',
    summary: 'MockRestServiceServer unit test verifying OpenWeatherMap geocoding, current weather lookup, and UTF-8 reply output.',
    content: weatherServiceTestJava,
  },
  {
    id: 'mail-config-test',
    name: 'WeatherMailIntegrationConfigTest.java',
    path: 'src/test/java/com/example/weatherbot/config/WeatherMailIntegrationConfigTest.java',
    category: 'Tests & Docs',
    language: 'java',
    summary: 'Tests recursive multipart MIME plain-text extraction and IMAP URL username encoding.',
    content: mailConfigTestJava,
  },
  {
    id: 'readme',
    name: 'README.md',
    path: 'README.md',
    category: 'Tests & Docs',
    language: 'markdown',
    summary: 'Local setup guide for Windows, macOS, Linux, IDEs, .env configuration, and Maven commands.',
    content: readmeMd,
  },
];
