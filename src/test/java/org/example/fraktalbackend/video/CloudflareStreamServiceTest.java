package org.example.fraktalbackend.video;

import io.jsonwebtoken.Claims;
import io.jsonwebtoken.Jws;
import io.jsonwebtoken.Jwts;
import org.example.fraktalbackend.exception.InvalidLessonMaterialException;
import org.example.fraktalbackend.model.LessonMaterialStatus;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpMethod;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.client.MockRestServiceServer;
import org.springframework.web.client.RestClient;

import java.time.Clock;
import java.time.Instant;
import java.time.ZoneOffset;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.content;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.header;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.method;
import static org.springframework.test.web.client.match.MockRestRequestMatchers.requestTo;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withStatus;
import static org.springframework.test.web.client.response.MockRestResponseCreators.withSuccess;

class CloudflareStreamServiceTest {
    private static final String VIDEO_ID = "ea95132c15732412d22c1476fa83f27a";
    private static final String API = "https://api.cloudflare.com/client/v4/accounts/acc123/stream/";

    @Test
    void notConfiguredMeansNoPlaybackUrlAndNoApiCalls() {
        CloudflareStreamService service = service(new CloudflareStreamProperties(), RestClient.builder());

        assertThat(service.isPlaybackConfigured()).isFalse();
        assertThat(service.signedPlayerUrl(VIDEO_ID)).isEmpty();
        assertThat(service.prepareVideo(VIDEO_ID)).isEmpty();
    }

    @Test
    void acceptsBareIdOrAnyCloudflareLink() {
        CloudflareStreamService service = service(new CloudflareStreamProperties(), RestClient.builder());

        assertThat(service.normalizeVideoId("  " + VIDEO_ID.toUpperCase() + " ")).isEqualTo(VIDEO_ID);
        assertThat(service.normalizeVideoId("https://customer-abc.cloudflarestream.com/" + VIDEO_ID + "/iframe"))
                .isEqualTo(VIDEO_ID);
        assertThat(service.normalizeVideoId("https://dash.cloudflare.com/0123/stream/videos/" + VIDEO_ID))
                .isEqualTo(VIDEO_ID);
        assertThatThrownBy(() -> service.normalizeVideoId("https://youtube.com/watch?v=abc"))
                .isInstanceOf(InvalidLessonMaterialException.class);
        assertThatThrownBy(() -> service.normalizeVideoId(" "))
                .isInstanceOf(InvalidLessonMaterialException.class);
    }

    @Test
    void signsShortLivedTokenWithJwkKey() {
        assertSignedLocally(TestSigningKeys.jwkBase64());
    }

    @Test
    void signsWithPemKeyInBothFormats() {
        assertSignedLocally(TestSigningKeys.pkcs1PemBase64());
        assertSignedLocally(TestSigningKeys.pkcs8PemBase64());
    }

    @Test
    void brokenSigningKeyStopsStartupWithClearMessage() {
        CloudflareStreamProperties properties = signingProperties("to-nie-jest-klucz");

        assertThatThrownBy(() -> service(properties, RestClient.builder()))
                .isInstanceOf(IllegalStateException.class)
                .hasMessageContaining("CLOUDFLARE_STREAM_SIGNING_KEY");
    }

    @Test
    void prepareVideoReadsStatusAndRequiresSignedUrls() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(API + VIDEO_ID))
                .andExpect(method(HttpMethod.GET))
                .andExpect(header("Authorization", "Bearer api-token"))
                .andRespond(withSuccess("""
                        {"success":true,"result":{"uid":"%s","readyToStream":true,"duration":754.4,
                         "status":{"state":"ready"}}}""".formatted(VIDEO_ID), MediaType.APPLICATION_JSON));
        server.expect(requestTo(API + VIDEO_ID))
                .andExpect(method(HttpMethod.POST))
                .andExpect(content().json("{\"uid\":\"%s\",\"requireSignedURLs\":true}".formatted(VIDEO_ID)))
                .andRespond(withSuccess("{\"success\":true,\"result\":{}}", MediaType.APPLICATION_JSON));

        CloudflareVideoInfo info = service(apiProperties(), builder).prepareVideo(VIDEO_ID).orElseThrow();

        assertThat(info.status()).isEqualTo(LessonMaterialStatus.READY);
        assertThat(info.durationSeconds()).isEqualTo(754);
        server.verify();
    }

    @Test
    void videoStillProcessingIsReportedAsProcessing() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(API + VIDEO_ID))
                .andRespond(withSuccess("""
                        {"success":true,"result":{"readyToStream":false,"duration":-1,"status":{"state":"inprogress"}}}""",
                        MediaType.APPLICATION_JSON));

        CloudflareVideoInfo info = service(apiProperties(), builder).fetchVideoInfo(VIDEO_ID).orElseThrow();

        assertThat(info.status()).isEqualTo(LessonMaterialStatus.PROCESSING);
        assertThat(info.durationSeconds()).isNull();
    }

    @Test
    void unknownVideoIdGivesFriendlyError() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(API + VIDEO_ID)).andRespond(withStatus(HttpStatus.NOT_FOUND));

        assertThatThrownBy(() -> service(apiProperties(), builder).prepareVideo(VIDEO_ID))
                .isInstanceOf(InvalidLessonMaterialException.class)
                .hasMessageContaining(VIDEO_ID);
    }

    @Test
    void withoutSigningKeyUsesApiTokenAndReusesIt() {
        RestClient.Builder builder = RestClient.builder();
        MockRestServiceServer server = MockRestServiceServer.bindTo(builder).build();
        server.expect(requestTo(API + VIDEO_ID + "/token"))
                .andExpect(method(HttpMethod.POST))
                .andRespond(withSuccess("{\"success\":true,\"result\":{\"token\":\"tok-123\"}}", MediaType.APPLICATION_JSON));

        CloudflareStreamProperties properties = apiProperties();
        properties.setCustomerCode("customer-abc123.cloudflarestream.com");
        CloudflareStreamService service = service(properties, builder);

        assertThat(service.signedPlayerUrl(VIDEO_ID))
                .contains("https://customer-abc123.cloudflarestream.com/tok-123/iframe");
        // Drugie otwarcie nie pyta Cloudflare ponownie (API ma limit zapytań).
        assertThat(service.signedPlayerUrl(VIDEO_ID))
                .contains("https://customer-abc123.cloudflarestream.com/tok-123/iframe");
        server.verify();
    }

    private void assertSignedLocally(String signingKey) {
        Instant now = Instant.parse("2026-12-17T12:00:00Z");
        CloudflareStreamProperties properties = signingProperties(signingKey);
        CloudflareStreamService service = new CloudflareStreamService(
                properties, RestClient.builder(), Clock.fixed(now, ZoneOffset.UTC));

        String url = service.signedPlayerUrl(VIDEO_ID).orElseThrow();

        assertThat(url).startsWith("https://customer-abc123.cloudflarestream.com/").endsWith("/iframe");
        String token = url.substring("https://customer-abc123.cloudflarestream.com/".length(), url.length() - "/iframe".length());
        assertThat(token).doesNotContain(VIDEO_ID);

        Jws<Claims> jws = Jwts.parserBuilder()
                .setSigningKey(TestSigningKeys.KEY_PAIR.getPublic())
                .setClock(() -> java.util.Date.from(now))
                .build()
                .parseClaimsJws(token);
        assertThat(jws.getHeader().getAlgorithm()).isEqualTo("RS256");
        assertThat(jws.getHeader().getKeyId()).isEqualTo("key-id-1");
        assertThat(jws.getBody().getSubject()).isEqualTo(VIDEO_ID);
        assertThat(jws.getBody().get("kid")).isEqualTo("key-id-1");
        assertThat(jws.getBody().getExpiration().toInstant()).isEqualTo(now.plusSeconds(30 * 60));
    }

    private static CloudflareStreamProperties signingProperties(String signingKey) {
        CloudflareStreamProperties properties = new CloudflareStreamProperties();
        properties.setCustomerCode("abc123");
        properties.setSigningKeyId("key-id-1");
        properties.setSigningKey(signingKey);
        properties.setTokenTtlMinutes(30);
        return properties;
    }

    private static CloudflareStreamProperties apiProperties() {
        CloudflareStreamProperties properties = new CloudflareStreamProperties();
        properties.setAccountId("acc123");
        properties.setApiToken("api-token");
        return properties;
    }

    private static CloudflareStreamService service(CloudflareStreamProperties properties, RestClient.Builder builder) {
        return new CloudflareStreamService(properties, builder, Clock.systemUTC());
    }
}
