package org.example.fraktalbackend.video;

import com.fasterxml.jackson.databind.JsonNode;
import io.jsonwebtoken.Jwts;
import io.jsonwebtoken.SignatureAlgorithm;
import lombok.extern.slf4j.Slf4j;
import org.example.fraktalbackend.exception.InvalidLessonMaterialException;
import org.example.fraktalbackend.model.LessonMaterialStatus;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.security.PrivateKey;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import java.util.Date;
import java.util.Map;
import java.util.Optional;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Integracja z Cloudflare Stream.
 *
 * <p>Filmy w Cloudflare mają włączone "requireSignedURLs", więc sam identyfikator filmu nic nie daje.
 * Odtwarzacz dostaje adres z krótko ważnym tokenem, generowanym dopiero po sprawdzeniu,
 * że użytkownik ma dostęp do lekcji. Skopiowany link przestaje działać po {@code tokenTtlMinutes}.</p>
 */
@Slf4j
@Service
public class CloudflareStreamService {
    private static final Pattern VIDEO_ID = Pattern.compile("(?<![0-9a-fA-F])([0-9a-fA-F]{32})(?![0-9a-fA-F])");
    private static final Duration MAX_TOKEN_TTL = Duration.ofHours(24);

    private final CloudflareStreamProperties properties;
    private final RestClient restClient;
    private final Clock clock;
    private final Map<String, CachedToken> apiTokenCache = new ConcurrentHashMap<>();
    private volatile PrivateKey signingKey;

    @Autowired
    public CloudflareStreamService(CloudflareStreamProperties properties, RestClient.Builder restClientBuilder) {
        this(properties, restClientBuilder, Clock.systemUTC());
    }

    CloudflareStreamService(CloudflareStreamProperties properties, RestClient.Builder restClientBuilder, Clock clock) {
        this.properties = properties;
        this.restClient = restClientBuilder.baseUrl(properties.getApiBaseUrl()).build();
        this.clock = clock;
        if (properties.hasSigningKey()) {
            // Błędny klucz ma zatrzymać start aplikacji, a nie wyjść dopiero przy pierwszym odtworzeniu.
            this.signingKey = StreamSigningKeyParser.parse(properties.getSigningKey());
        }
    }

    public boolean isPlaybackConfigured() {
        return properties.canSignPlayback();
    }

    public boolean isApiConfigured() {
        return properties.hasApiAccess();
    }

    /**
     * Wyciąga 32-znakowe ID filmu z tego, co wkleił admin: samego ID albo dowolnego linku z Cloudflare
     * (np. https://customer-abc.cloudflarestream.com/&lt;ID&gt;/iframe lub adresu z Dashboardu).
     */
    public String normalizeVideoId(String input) {
        if (input == null || input.isBlank()) {
            throw new InvalidLessonMaterialException("Podaj ID wideo z Cloudflare Stream.");
        }
        Matcher matcher = VIDEO_ID.matcher(input.trim());
        if (!matcher.find()) {
            throw new InvalidLessonMaterialException(
                    "To nie wygląda na ID wideo z Cloudflare Stream (32 znaki: cyfry i litery a-f).");
        }
        return matcher.group(1).toLowerCase();
    }

    /**
     * Sprawdza film w Cloudflare i włącza dla niego podpisane linki. Bez tokenu API zwraca pusty wynik
     * (np. lokalnie, zanim Cloudflare zostanie skonfigurowany).
     */
    public Optional<CloudflareVideoInfo> prepareVideo(String videoId) {
        if (!properties.hasApiAccess()) {
            return Optional.empty();
        }
        CloudflareVideoInfo info = fetchVideoInfo(videoId).orElseThrow();
        requireSignedUrls(videoId);
        return Optional.of(info);
    }

    /** Aktualny stan filmu w Cloudflare (np. czy skończył się przetwarzać). */
    public Optional<CloudflareVideoInfo> fetchVideoInfo(String videoId) {
        if (!properties.hasApiAccess()) {
            return Optional.empty();
        }
        try {
            JsonNode body = restClient.get()
                    .uri("/accounts/{accountId}/stream/{videoId}", properties.getAccountId(), videoId)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .retrieve()
                    .body(JsonNode.class);
            return Optional.of(toVideoInfo(result(body)));
        } catch (HttpClientErrorException.NotFound exception) {
            throw new InvalidLessonMaterialException(
                    "Cloudflare nie zna wideo o ID " + videoId + ". Sprawdź, czy ID jest poprawne i czy film jest na tym koncie.");
        } catch (RestClientException exception) {
            throw new CloudflareStreamException("Nie udało się pobrać informacji o wideo z Cloudflare.", exception);
        }
    }

    /**
     * Adres odtwarzacza Cloudflare z podpisanym tokenem albo pusty wynik, gdy Cloudflare nie jest
     * skonfigurowany. Wolno go wywołać dopiero po sprawdzeniu dostępu do lekcji.
     */
    public Optional<String> signedPlayerUrl(String videoId) {
        if (!properties.canSignPlayback() || videoId == null || videoId.isBlank()) {
            return Optional.empty();
        }
        String token = properties.hasSigningKey() ? signLocally(videoId) : tokenFromApi(videoId);
        return Optional.of("https://customer-" + customerCode() + ".cloudflarestream.com/" + token + "/iframe");
    }

    private String signLocally(String videoId) {
        Instant now = clock.instant();
        return Jwts.builder()
                .setHeaderParam("kid", properties.getSigningKeyId())
                .claim("kid", properties.getSigningKeyId())
                .setSubject(videoId)
                .setExpiration(Date.from(now.plus(tokenTtl())))
                .signWith(signingKey, SignatureAlgorithm.RS256)
                .compact();
    }

    /**
     * Zapasowa droga bez klucza podpisującego: token z API Cloudflare. API ma limit zapytań,
     * więc token dla danego filmu jest używany ponownie, dopóki zostało mu ponad pół ważności.
     */
    private String tokenFromApi(String videoId) {
        Instant now = clock.instant();
        CachedToken cached = apiTokenCache.get(videoId);
        if (cached != null && cached.reuseUntil().isAfter(now)) {
            return cached.token();
        }

        Instant expiresAt = now.plus(tokenTtl());
        try {
            JsonNode body = restClient.post()
                    .uri("/accounts/{accountId}/stream/{videoId}/token", properties.getAccountId(), videoId)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("exp", expiresAt.getEpochSecond()))
                    .retrieve()
                    .body(JsonNode.class);
            String token = result(body).path("token").asText();
            if (token.isBlank()) {
                throw new CloudflareStreamException("Cloudflare nie zwrócił tokenu do odtwarzania.");
            }
            apiTokenCache.put(videoId, new CachedToken(token, now.plus(tokenTtl().dividedBy(2))));
            return token;
        } catch (RestClientException exception) {
            throw new CloudflareStreamException("Nie udało się pobrać tokenu odtwarzania z Cloudflare.", exception);
        }
    }

    private void requireSignedUrls(String videoId) {
        try {
            restClient.post()
                    .uri("/accounts/{accountId}/stream/{videoId}", properties.getAccountId(), videoId)
                    .header(HttpHeaders.AUTHORIZATION, bearer())
                    .contentType(MediaType.APPLICATION_JSON)
                    .body(Map.of("uid", videoId, "requireSignedURLs", true))
                    .retrieve()
                    .toBodilessEntity();
        } catch (RestClientException exception) {
            throw new CloudflareStreamException(
                    "Nie udało się włączyć podpisanych linków dla wideo w Cloudflare.", exception);
        }
    }

    private static CloudflareVideoInfo toVideoInfo(JsonNode video) {
        String state = video.path("status").path("state").asText("");
        LessonMaterialStatus status;
        if (video.path("readyToStream").asBoolean(false)) {
            status = LessonMaterialStatus.READY;
        } else if ("error".equalsIgnoreCase(state)) {
            status = LessonMaterialStatus.FAILED;
        } else {
            status = LessonMaterialStatus.PROCESSING;
        }

        double duration = video.path("duration").asDouble(-1);
        Integer durationSeconds = duration > 0 ? (int) Math.round(duration) : null;
        return new CloudflareVideoInfo(status, durationSeconds);
    }

    private static JsonNode result(JsonNode body) {
        if (body == null || !body.path("success").asBoolean(false)) {
            throw new CloudflareStreamException("Cloudflare zwrócił błąd: " + (body == null ? "pusta odpowiedź" : body.path("errors")));
        }
        return body.path("result");
    }

    private Duration tokenTtl() {
        Duration ttl = Duration.ofMinutes(Math.max(1, properties.getTokenTtlMinutes()));
        return ttl.compareTo(MAX_TOKEN_TTL) > 0 ? MAX_TOKEN_TTL : ttl;
    }

    private String customerCode() {
        String code = properties.getCustomerCode().trim();
        // Pozwalamy wkleić cały host: customer-xxxx.cloudflarestream.com.
        return code.replaceFirst("^(https?://)?customer-", "").replaceFirst("\\.cloudflarestream\\.com.*$", "");
    }

    private String bearer() {
        return "Bearer " + properties.getApiToken();
    }

    private record CachedToken(String token, Instant reuseUntil) {
    }
}
