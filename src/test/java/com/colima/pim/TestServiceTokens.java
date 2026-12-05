package com.colima.pim;

import com.nimbusds.jose.JOSEException;
import com.nimbusds.jose.JWSAlgorithm;
import com.nimbusds.jose.JWSHeader;
import com.nimbusds.jose.crypto.RSASSASigner;
import com.nimbusds.jose.jwk.JWKSet;
import com.nimbusds.jose.jwk.KeyUse;
import com.nimbusds.jose.jwk.RSAKey;
import com.nimbusds.jwt.JWTClaimsSet;
import com.nimbusds.jwt.SignedJWT;
import com.sun.net.httpserver.HttpServer;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.context.annotation.Bean;
import org.springframework.test.context.DynamicPropertyRegistrar;

import java.io.IOException;
import java.io.OutputStream;
import java.io.UncheckedIOException;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.security.KeyPair;
import java.security.KeyPairGenerator;
import java.security.NoSuchAlgorithmException;
import java.security.interfaces.RSAPublicKey;
import java.time.Instant;
import java.util.Date;
import java.util.function.Consumer;

// Fake b2b-auth: publishes its key and signs the tokens of the tests
@TestConfiguration(proxyBeanMethods = false)
public class TestServiceTokens {

    public static final KeyPair AUTH_KEYS = newKeyPair();

    private static final HttpServer AUTH = start();

    @Bean
    static DynamicPropertyRegistrar authServer() {
        return registry -> registry.add("AUTH_BASE_URL", () -> "http://localhost:" + AUTH.getAddress().getPort());
    }

    public static String bffToken() {
        return token(AUTH_KEYS, claims -> { });
    }

    public static String omsToken() {
        return token(AUTH_KEYS, claims -> claims.subject("b2b-oms").claim("scope", "stock:reserve"));
    }

    // Valid bff claims that each test may override
    public static String token(KeyPair keys, Consumer<JWTClaimsSet.Builder> changes) {
        Instant now = Instant.now();
        JWTClaimsSet.Builder claims = new JWTClaimsSet.Builder()
                .issuer("b2b-auth")
                .subject("b2b-bff")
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

    private static HttpServer start() {
        RSAKey key = new RSAKey.Builder((RSAPublicKey) AUTH_KEYS.getPublic()).keyUse(KeyUse.SIGNATURE).build();
        byte[] keys = new JWKSet(key).toString().getBytes(StandardCharsets.UTF_8);
        try {
            HttpServer server = HttpServer.create(new InetSocketAddress("localhost", 0), 0);
            server.createContext("/.well-known/jwks.json", exchange -> {
                exchange.getResponseHeaders().add("Content-Type", "application/json");
                exchange.sendResponseHeaders(200, keys.length);
                try (OutputStream body = exchange.getResponseBody()) {
                    body.write(keys);
                }
            });
            server.start();
            return server;
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }
}
