package com.example.weatherbot.config;

import com.example.weatherbot.model.EmailWeatherRequest;
import com.example.weatherbot.model.ParsedQuery;
import com.example.weatherbot.service.LocationExtractor;
import com.example.weatherbot.service.WeatherService;
import jakarta.annotation.PreDestroy;
import jakarta.mail.Address;
import jakarta.mail.Flags;
import jakarta.mail.Folder;
import jakarta.mail.FolderClosedException;
import jakarta.mail.MessagingException;
import jakarta.mail.Multipart;
import jakarta.mail.Part;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.mail.search.AndTerm;
import jakarta.mail.search.FlagTerm;
import jakarta.mail.search.SearchTerm;
import jakarta.mail.search.SubjectTerm;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.integration.StaticMessageHeaderAccessor;
import org.springframework.integration.channel.ExecutorChannel;
import org.springframework.integration.core.MessageSelector;
import org.springframework.integration.dsl.IntegrationFlow;
import org.springframework.integration.dsl.Pollers;
import org.springframework.integration.mail.dsl.Mail;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessageHelper;
import org.springframework.messaging.Message;
import org.springframework.messaging.MessageChannel;
import org.springframework.messaging.MessageHandler;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;

import java.io.Closeable;
import java.io.IOException;
import java.io.InputStream;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * Spring Integration IMAP polling flow that fetches unread Gmail messages matching
 * "Find weather Details", eagerly extracts plain-text content while the IMAP folder
 * is open, marks messages SEEN, and dispatches detached requests to a worker pool
 * so rapid multi-email bursts never block IMAP or trigger FolderClosedException.
 */
@Configuration
public class WeatherMailIntegrationConfig {

    private static final Logger log = LoggerFactory.getLogger(WeatherMailIntegrationConfig.class);

    private final LocationExtractor locationExtractor;
    private final WeatherService weatherService;
    private final JavaMailSender mailSender;
    private final String imapUrl;
    private final long pollDelayMs;
    private final String targetSubject;
    private final String botUsername;
    private final ThreadPoolTaskExecutor replyExecutor;
    private final AtomicBoolean firstPollLogged = new AtomicBoolean(false);
    private final Set<String> loggedSkippedIds = Collections.synchronizedSet(
            Collections.newSetFromMap(new LinkedHashMap<>(256, 0.75f, true) {
                @Override
                protected boolean removeEldestEntry(Map.Entry<String, Boolean> eldest) {
                    return size() > 200;
                }
            })
    );

    public WeatherMailIntegrationConfig(
            LocationExtractor locationExtractor,
            WeatherService weatherService,
            JavaMailSender mailSender,
            @Value("${weatherbot.imap.url}") String imapUrl,
            @Value("${weatherbot.imap.poll-delay-ms:15000}") long pollDelayMs,
            @Value("${weatherbot.imap.target-subject:Find weather Details}") String targetSubject,
            @Value("${weatherbot.gmail.username}") String botUsername
    ) {
        this.locationExtractor = locationExtractor;
        this.weatherService = weatherService;
        this.mailSender = mailSender;
        this.imapUrl = normalizeImapUrl(imapUrl);
        this.pollDelayMs = pollDelayMs;
        this.targetSubject = targetSubject;
        this.botUsername = botUsername;

        this.replyExecutor = new ThreadPoolTaskExecutor();
        this.replyExecutor.setCorePoolSize(2);
        this.replyExecutor.setMaxPoolSize(2);
        this.replyExecutor.setQueueCapacity(200);
        this.replyExecutor.setThreadNamePrefix("weather-reply-");
        this.replyExecutor.setWaitForTasksToCompleteOnShutdown(true);
        this.replyExecutor.setAwaitTerminationSeconds(15);
        this.replyExecutor.initialize();
    }

    @PreDestroy
    public void shutdownExecutor() {
        replyExecutor.shutdown();
    }

    /**
     * Ensures an unencoded '@' in the IMAP username (e.g. user@gmail.com) is safely
     * encoded as '%40' so Jakarta Mail's URLName parses the host correctly.
     */
    static String normalizeImapUrl(String rawUrl) {
        if (rawUrl == null || !rawUrl.startsWith("imaps://")) {
            return rawUrl;
        }
        int schemeEnd = "imaps://".length();
        int lastAt = rawUrl.lastIndexOf('@');
        if (lastAt <= schemeEnd) {
            return rawUrl;
        }
        String credentials = rawUrl.substring(schemeEnd, lastAt);
        int colonIdx = credentials.indexOf(':');
        if (colonIdx <= 0) {
            return rawUrl;
        }
        String username = credentials.substring(0, colonIdx);
        String password = credentials.substring(colonIdx + 1);
        String safeUsername = username.contains("@")
                ? URLEncoder.encode(username, StandardCharsets.UTF_8)
                : username;
        return "imaps://" + safeUsername + ":" + password + rawUrl.substring(lastAt);
    }

    @Bean
    public MessageChannel weatherReplyChannel() {
        return new ExecutorChannel(replyExecutor);
    }

    @Bean
    public IntegrationFlow imapWeatherBotFlow(
            @Qualifier("weatherReplyChannel") MessageChannel weatherReplyChannel) {
        return IntegrationFlow
                .from(Mail.imapInboundAdapter(imapUrl)
                                .shouldDeleteMessages(false)
                                .shouldMarkMessagesAsRead(false)
                                .autoCloseFolder(false)
                                .simpleContent(false)
                                .searchTermStrategy((supportedFlags, folder) -> buildUnreadSubjectSearchTerm(folder))
                                .javaMailProperties(imapProperties()),
                        e -> e.poller(Pollers.fixedDelay(pollDelayMs).maxMessagesPerPoll(50)))
                .filter((MessageSelector) this::isExactTargetSubject,
                        filterSpec -> filterSpec.discardChannel("nullChannel"))
                .handle((MessageHandler) message -> materializeAndDispatch(message, weatherReplyChannel))
                .get();
    }

    @Bean
    public IntegrationFlow weatherReplyFlow(
            @Qualifier("weatherReplyChannel") MessageChannel weatherReplyChannel) {
        return IntegrationFlow
                .from(weatherReplyChannel)
                .handle((MessageHandler) this::processDetachedReply)
                .get();
    }

    private SearchTerm buildUnreadSubjectSearchTerm(Folder folder) {
        if (firstPollLogged.compareAndSet(false, true)) {
            log.info("IMAP poller connected to INBOX (searching unread emails matching '{}')", targetSubject);
        }
        try {
            if (folder != null && folder.isOpen()) {
                folder.getMessageCount();
            }
        } catch (MessagingException ex) {
            log.debug("IMAP folder sync check failed: {}", ex.getMessage());
        }
        FlagTerm unreadTerm = new FlagTerm(new Flags(Flags.Flag.SEEN), false);
        SubjectTerm subjectTerm = new SubjectTerm(targetSubject);
        return new AndTerm(unreadTerm, subjectTerm);
    }

    private Properties imapProperties() {
        Properties props = new Properties();
        props.setProperty("mail.store.protocol", "imaps");
        props.setProperty("mail.imaps.ssl.enable", "true");
        props.setProperty("mail.imaps.peek", "true");
        props.setProperty("mail.imaps.connectiontimeout", "10000");
        props.setProperty("mail.imaps.timeout", "15000");
        props.setProperty("mail.imaps.writetimeout", "10000");
        return props;
    }

    /**
     * JavaMail's SubjectTerm performs substring matching; enforce an exact case-insensitive match
     * so replies ("Re: Find weather Details") or unrelated subjects are skipped.
     */
    private boolean isExactTargetSubject(Message<?> message) {
        Object payload = message.getPayload();
        if (!(payload instanceof MimeMessage mimeMessage)) {
            return false;
        }
        try {
            String subject = mimeMessage.getSubject();
            boolean exact = subject != null && subject.trim().equalsIgnoreCase(targetSubject.trim());
            if (!exact) {
                String messageId = Optional.ofNullable(mimeMessage.getMessageID())
                        .orElse(String.valueOf(subject));
                if (loggedSkippedIds.add(messageId)) {
                    log.info("Skipping unread email with non-exact subject '{}' (expected '{}')",
                            subject, targetSubject);
                }
            }
            return exact;
        } catch (MessagingException ex) {
            if (isFolderClosedException(ex)) {
                log.warn("IMAP folder closed while checking subject; resetting connection for next poll.");
                closeQuietly(message);
            } else {
                log.warn("Failed to inspect email subject: {}", ex.getMessage());
            }
            return false;
        }
    }

    /**
     * Runs synchronously on the IMAP poller thread while the folder is open: reads the
     * sender, subject, and body into memory, marks the IMAP message SEEN, and hands off
     * the detached request to {@code weatherReplyChannel}.
     */
    private void materializeAndDispatch(Message<?> message, MessageChannel weatherReplyChannel) {
        Object payload = message.getPayload();
        if (!(payload instanceof MimeMessage incoming)) {
            return;
        }

        try {
            String originalSubject = Optional.ofNullable(incoming.getSubject()).orElse(targetSubject);
            String recipient = extractReplyAddress(incoming);

            if (recipient == null || recipient.equalsIgnoreCase(botUsername)) {
                log.info("Skipping message with missing or self sender address: {}", recipient);
                incoming.setFlag(Flags.Flag.SEEN, true);
                return;
            }

            String bodyText = extractPlainText(incoming);
            incoming.setFlag(Flags.Flag.SEEN, true);
            log.info("Queued weather email from '{}' with subject '{}'", recipient, originalSubject);

            EmailWeatherRequest request = new EmailWeatherRequest(originalSubject, recipient, bodyText);
            weatherReplyChannel.send(MessageBuilder.withPayload(request).build());
        } catch (Exception ex) {
            if (isFolderClosedException(ex)) {
                log.warn("IMAP folder closed while reading message; resetting connection for next poll.");
                closeQuietly(message);
            } else {
                log.error("Failed to read incoming weather email: {}", ex.getMessage(), ex);
            }
        }
    }

    private void processDetachedReply(Message<?> message) {
        if (!(message.getPayload() instanceof EmailWeatherRequest request)) {
            return;
        }

        try {
            Optional<ParsedQuery> parsedQuery = locationExtractor.extract(request.bodyText());
            String replyBody = parsedQuery
                    .map(weatherService::fetchWeatherReport)
                    .orElseGet(weatherService::buildClarificationReply);

            sendUtf8ReplyWithRetry(request.recipient(), request.originalSubject(), replyBody);
            log.info("Sent weather reply to '{}' for subject '{}'", request.recipient(), request.originalSubject());
        } catch (Exception ex) {
            log.error("Failed to send weather reply to '{}': {}", request.recipient(), ex.getMessage(), ex);
        }
    }

    private void sendUtf8ReplyWithRetry(String toAddress, String originalSubject, String replyBody)
            throws MessagingException {
        int maxAttempts = 2;
        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                sendUtf8Reply(toAddress, originalSubject, replyBody);
                return;
            } catch (MailException | MessagingException ex) {
                if (attempt == maxAttempts) {
                    throw ex;
                }
                log.warn("SMTP send attempt {} failed for '{}', retrying shortly: {}",
                        attempt, toAddress, ex.getMessage());
                try {
                    Thread.sleep(1500);
                } catch (InterruptedException interrupted) {
                    Thread.currentThread().interrupt();
                    throw ex;
                }
            }
        }
    }

    private boolean isFolderClosedException(Throwable throwable) {
        Throwable current = throwable;
        while (current != null) {
            if (current instanceof FolderClosedException) {
                return true;
            }
            current = current.getCause();
        }
        return false;
    }

    private void closeQuietly(Message<?> message) {
        Closeable closeable = StaticMessageHeaderAccessor.getCloseableResource(message);
        if (closeable != null) {
            try {
                closeable.close();
            } catch (IOException ex) {
                log.debug("Ignoring error while closing IMAP folder resource: {}", ex.getMessage());
            }
        }
    }

    private String extractReplyAddress(MimeMessage incoming) throws MessagingException {
        Address[] addresses = incoming.getReplyTo();
        if (addresses == null || addresses.length == 0) {
            addresses = incoming.getFrom();
        }
        if (addresses == null || addresses.length == 0) {
            return null;
        }
        if (addresses[0] instanceof InternetAddress internetAddress) {
            return internetAddress.getAddress();
        }
        return addresses[0].toString();
    }

    private void sendUtf8Reply(String toAddress, String originalSubject, String replyBody) throws MessagingException {
        MimeMessage reply = mailSender.createMimeMessage();
        MimeMessageHelper helper = new MimeMessageHelper(reply, false, StandardCharsets.UTF_8.name());
        helper.setFrom(botUsername);
        helper.setTo(toAddress);
        helper.setSubject(originalSubject.toLowerCase().startsWith("re:") ? originalSubject : "Re: " + originalSubject);
        helper.setText(replyBody, false);
        mailSender.send(reply);
    }

    /**
     * Recursively traverses MIME parts to extract plain-text content.
     * Falls back to stripped text/html only if no text/plain part is available.
     */
    public static String extractPlainText(Part part) throws MessagingException, IOException {
        Object content = part.getContent();

        if (content instanceof Multipart multipart) {
            return extractFromMultipart(multipart);
        }

        if (content instanceof Part nestedPart) {
            return extractPlainText(nestedPart);
        }

        if (part.isMimeType("text/plain")) {
            return contentToString(content);
        }

        if (part.isMimeType("text/html")) {
            return stripHtml(contentToString(content));
        }

        return "";
    }

    private static String extractFromMultipart(Multipart multipart) throws MessagingException, IOException {
        String htmlFallback = null;

        for (int i = 0; i < multipart.getCount(); i++) {
            Part bodyPart = multipart.getBodyPart(i);
            if (Part.ATTACHMENT.equalsIgnoreCase(bodyPart.getDisposition())) {
                continue;
            }
            Object bodyContent = bodyPart.getContent();
            if (bodyContent instanceof Multipart nestedMultipart) {
                String nested = extractFromMultipart(nestedMultipart);
                if (!nested.isBlank()) {
                    return nested;
                }
            } else if (bodyPart.isMimeType("text/plain")) {
                String plain = contentToString(bodyContent);
                if (!plain.isBlank()) {
                    return plain;
                }
            } else if (bodyPart.isMimeType("multipart/*")) {
                String nested = extractPlainText(bodyPart);
                if (!nested.isBlank()) {
                    return nested;
                }
            } else if (bodyPart.isMimeType("text/html") && htmlFallback == null) {
                String html = contentToString(bodyContent);
                if (!html.isBlank()) {
                    htmlFallback = stripHtml(html);
                }
            }
        }
        return htmlFallback != null ? htmlFallback : "";
    }

    private static String contentToString(Object content) throws IOException {
        if (content == null) {
            return "";
        }
        if (content instanceof String text) {
            return text;
        }
        if (content instanceof InputStream inputStream) {
            return new String(inputStream.readAllBytes(), StandardCharsets.UTF_8);
        }
        return content.toString();
    }

    private static String stripHtml(String html) {
        return html
                .replaceAll("(?is)<style[^>]*>.*?</style>", " ")
                .replaceAll("(?is)<script[^>]*>.*?</script>", " ")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>|</div>|</li>", "\n")
                .replaceAll("<[^>]+>", " ")
                .replace("&nbsp;", " ")
                .replace("&amp;", "&")
                .replace("&lt;", "<")
                .replace("&gt;", ">")
                .replaceAll("[ \\t]+", " ")
                .trim();
    }
}
