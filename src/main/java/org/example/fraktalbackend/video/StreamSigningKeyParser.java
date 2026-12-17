package org.example.fraktalbackend.video;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

import java.io.ByteArrayOutputStream;
import java.math.BigInteger;
import java.nio.charset.StandardCharsets;
import java.security.KeyFactory;
import java.security.PrivateKey;
import java.security.spec.PKCS8EncodedKeySpec;
import java.security.spec.RSAPrivateCrtKeySpec;
import java.util.Base64;

/**
 * Czyta klucz podpisujący Cloudflare Stream. Akceptuje oba formaty, które zwraca Cloudflare
 * przy tworzeniu klucza: "jwk" i "pem" (zakodowane base64), a także już zdekodowany JWK lub PEM.
 */
final class StreamSigningKeyParser {
    private static final ObjectMapper OBJECT_MAPPER = new ObjectMapper();
    // AlgorithmIdentifier dla rsaEncryption (OID 1.2.840.113549.1.1.1) z parametrem NULL.
    private static final byte[] RSA_ALGORITHM_IDENTIFIER = {
            0x30, 0x0d, 0x06, 0x09, 0x2a, (byte) 0x86, 0x48, (byte) 0x86, (byte) 0xf7, 0x0d, 0x01, 0x01, 0x01, 0x05, 0x00
    };

    private StreamSigningKeyParser() {
    }

    static PrivateKey parse(String configuredValue) {
        String value = configuredValue.trim();
        try {
            String decoded = looksDecoded(value)
                    ? value
                    : new String(Base64.getMimeDecoder().decode(value), StandardCharsets.UTF_8).trim();

            if (decoded.startsWith("{")) {
                return fromJwk(decoded);
            }
            if (decoded.contains("-----BEGIN")) {
                return fromPem(decoded);
            }
        } catch (IllegalArgumentException | java.io.IOException | java.security.GeneralSecurityException exception) {
            throw new IllegalStateException(
                    "Nie udało się odczytać klucza CLOUDFLARE_STREAM_SIGNING_KEY. Wklej wartość pola \"jwk\" "
                            + "albo \"pem\" z odpowiedzi Cloudflare (bez cudzysłowów).", exception);
        }
        throw new IllegalStateException(
                "CLOUDFLARE_STREAM_SIGNING_KEY nie wygląda na klucz JWK ani PEM. Wklej wartość pola \"jwk\" "
                        + "albo \"pem\" z odpowiedzi Cloudflare (bez cudzysłowów).");
    }

    private static boolean looksDecoded(String value) {
        return value.startsWith("{") || value.startsWith("-----BEGIN");
    }

    private static PrivateKey fromJwk(String json) throws java.io.IOException, java.security.GeneralSecurityException {
        JsonNode jwk = OBJECT_MAPPER.readTree(json);
        RSAPrivateCrtKeySpec spec = new RSAPrivateCrtKeySpec(
                number(jwk, "n"),
                number(jwk, "e"),
                number(jwk, "d"),
                number(jwk, "p"),
                number(jwk, "q"),
                number(jwk, "dp"),
                number(jwk, "dq"),
                number(jwk, "qi")
        );
        return KeyFactory.getInstance("RSA").generatePrivate(spec);
    }

    private static BigInteger number(JsonNode jwk, String field) {
        JsonNode node = jwk.get(field);
        if (node == null || node.asText().isBlank()) {
            throw new IllegalArgumentException("JWK nie ma pola " + field);
        }
        return new BigInteger(1, Base64.getUrlDecoder().decode(node.asText()));
    }

    private static PrivateKey fromPem(String pem) throws java.security.GeneralSecurityException {
        boolean pkcs1 = pem.contains("BEGIN RSA PRIVATE KEY");
        String body = pem.replaceAll("-----[A-Z ]+-----", "").replaceAll("\\s", "");
        byte[] der = Base64.getDecoder().decode(body);
        byte[] pkcs8 = pkcs1 ? wrapPkcs1(der) : der;
        return KeyFactory.getInstance("RSA").generatePrivate(new PKCS8EncodedKeySpec(pkcs8));
    }

    /** Zamienia klucz PKCS#1 ("BEGIN RSA PRIVATE KEY") na PKCS#8, który rozumie Java. */
    private static byte[] wrapPkcs1(byte[] pkcs1) {
        ByteArrayOutputStream content = new ByteArrayOutputStream();
        content.writeBytes(new byte[]{0x02, 0x01, 0x00}); // version 0
        content.writeBytes(RSA_ALGORITHM_IDENTIFIER);
        content.write(0x04); // OCTET STRING
        content.writeBytes(derLength(pkcs1.length));
        content.writeBytes(pkcs1);

        byte[] inner = content.toByteArray();
        ByteArrayOutputStream result = new ByteArrayOutputStream();
        result.write(0x30); // SEQUENCE
        result.writeBytes(derLength(inner.length));
        result.writeBytes(inner);
        return result.toByteArray();
    }

    private static byte[] derLength(int length) {
        if (length < 0x80) {
            return new byte[]{(byte) length};
        }
        if (length <= 0xff) {
            return new byte[]{(byte) 0x81, (byte) length};
        }
        if (length <= 0xffff) {
            return new byte[]{(byte) 0x82, (byte) (length >> 8), (byte) length};
        }
        return new byte[]{(byte) 0x83, (byte) (length >> 16), (byte) (length >> 8), (byte) length};
    }
}
