package org.example.fraktalbackend.video;

import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.interfaces.RSAPrivateCrtKey;
import java.util.Arrays;
import java.util.Base64;

/** Klucze RSA w tych samych formatach, w jakich Cloudflare zwraca klucz podpisujący (base64 z JWK albo PEM). */
public final class TestSigningKeys {
    public static final KeyPair KEY_PAIR = generate();

    private TestSigningKeys() {
    }

    public static String jwkBase64() {
        RSAPrivateCrtKey key = (RSAPrivateCrtKey) KEY_PAIR.getPrivate();
        String json = "{\"kty\":\"RSA\",\"alg\":\"RS256\",\"kid\":\"test-key\","
                + "\"n\":\"" + b64(key.getModulus()) + "\","
                + "\"e\":\"" + b64(key.getPublicExponent()) + "\","
                + "\"d\":\"" + b64(key.getPrivateExponent()) + "\","
                + "\"p\":\"" + b64(key.getPrimeP()) + "\","
                + "\"q\":\"" + b64(key.getPrimeQ()) + "\","
                + "\"dp\":\"" + b64(key.getPrimeExponentP()) + "\","
                + "\"dq\":\"" + b64(key.getPrimeExponentQ()) + "\","
                + "\"qi\":\"" + b64(key.getCrtCoefficient()) + "\"}";
        return Base64.getEncoder().encodeToString(json.getBytes(StandardCharsets.UTF_8));
    }

    public static String pkcs8PemBase64() {
        return pemBase64("PRIVATE KEY", KEY_PAIR.getPrivate().getEncoded());
    }

    public static String pkcs1PemBase64() {
        byte[] pkcs8 = KEY_PAIR.getPrivate().getEncoded();
        // Dla klucza 2048 bit: SEQUENCE(4) + version(3) + AlgorithmIdentifier(15) + nagłówek OCTET STRING(4).
        return pemBase64("RSA PRIVATE KEY", Arrays.copyOfRange(pkcs8, 26, pkcs8.length));
    }

    private static String pemBase64(String label, byte[] der) {
        String pem = "-----BEGIN " + label + "-----\n"
                + Base64.getMimeEncoder(64, "\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(der)
                + "\n-----END " + label + "-----\n";
        return Base64.getEncoder().encodeToString(pem.getBytes(StandardCharsets.UTF_8));
    }

    private static String b64(java.math.BigInteger value) {
        byte[] bytes = value.toByteArray();
        if (bytes.length > 1 && bytes[0] == 0) {
            bytes = Arrays.copyOfRange(bytes, 1, bytes.length);
        }
        return Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
    }

    private static KeyPair generate() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (java.security.NoSuchAlgorithmException exception) {
            throw new IllegalStateException(exception);
        }
    }
}
