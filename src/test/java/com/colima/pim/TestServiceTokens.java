package com.colima.pim;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.time.Instant;
import java.util.Base64;
import java.util.Date;
import java.util.function.Consumer;

@TestConfiguration(proxyBeanMethods = false)
public class TestServiceTokens {

    public static final KeyPair BFF_KEYS = newKeyPair();

    public static final KeyPair OMS_KEYS = newKeyPair();

    @Bean
    static DynamicPropertyRegistrar bffPublicKey() {
        String bff = "file:" + writePublicKey(BFF_KEYS);
        String oms = "file:" + writePublicKey(OMS_KEYS);
        return registry -> {
            registry.add("BFF_PUBLIC_KEY_LOCATION", () -> bff);
            registry.add("OMS_PUBLIC_KEY_LOCATION", () -> oms);
        };
    }

    public static String bffToken() {
        return token(BFF_KEYS, claims -> { });
    }

    public static String omsToken() {
        return token(OMS_KEYS, claims -> claims.issuer("b2b-oms").claim("scope", "stock:reserve"));
    }

    // Valid bff claims that each test may override
    public static String token(KeyPair keys, Consumer<JWTClaimsSet.Builder> changes) {
        Instant now = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer("b2b-bff")
                .audience("b2b-pim")
                .claim("scope", "catalog:read")
                .issueTime(Date.from(now))
                .expirationTime(Date.from(now.plusSeconds(120)));
        changes.accept(claims);
        SignedJWT jwt = new SignedJWT(new JWSHeader(JWSAlgorithm.RS256), claims.build());
        try {
            jwt.sign(new RSASSASigner(keys.getPrivate()));
        } catch (JOSEException e) {
            throw new IllegalStateException(e);
        }
        return jwt.serialize();
    }

    public static KeyPair newKeyPair() {
        try {
            KeyPairGenerator generator = KeyPairGenerator.getInstance("RSA");
            generator.initialize(2048);
            return generator.generateKeyPair();
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static Path writePublicKey(KeyPair keys) {
        String body = Base64.getMimeEncoder(64, "\n".getBytes()).encodeToString(keys.getPublic().getEncoded());
        try {
            Path file = Files.createTempFile("bff", ".pub.pem");
            file.toFile().deleteOnExit();
            return Files.writeString(file, "-----BEGIN PUBLIC KEY-----\n" + body + "\n-----END PUBLIC KEY-----\n");
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
