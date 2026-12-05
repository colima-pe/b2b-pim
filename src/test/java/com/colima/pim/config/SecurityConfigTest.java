package com.colima.pim.config;

import com.colima.pim.TestContracts;
import com.colima.pim.TestServiceTokens;
import com.colima.pim.TestcontainersConfiguration;

import com.nimbusds.jwt.JWTClaimsSet;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;

import java.time.Instant;
import java.util.Date;
import java.util.function.Consumer;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Tag("component")
@Import({TestcontainersConfiguration.class, TestServiceTokens.class})
@SpringBootTest
@AutoConfigureMockMvc
class SecurityConfigTest {

    @Autowired
    MockMvc mvc;

    @Test
    void acceptsValidToken() throws Exception {
        call(TestServiceTokens.bffToken())
                .andExpect(status().isOk())
                .andExpect(TestContracts.matchesCatalog());
    }

    @Test
    void rejectsMissingToken() throws Exception {
        mvc.perform(get("/api/v1/brands"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsTokenForAnotherService() throws Exception {
        call(with(claims -> claims.audience("b2b-oms"))).andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsUnknownIssuer() throws Exception {
        call(with(claims -> claims.issuer("someone"))).andExpect(status().isUnauthorized());
    }

    // A valid signature is not enough: pim decides what each client may do
    @Test
    void grantsNothingToAnUnknownClient() throws Exception {
        call(with(claims -> claims.subject("someone"))).andExpect(status().isForbidden());
    }

    @Test
    void rejectsWrongSigningKey() throws Exception {
        call(TestServiceTokens.token(TestServiceTokens.newKeyPair(), claims -> { }))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsExpiredToken() throws Exception {
        Instant past = Instant.now().minusSeconds(600);
        call(with(claims -> claims.issueTime(Date.from(past)).expirationTime(Date.from(past.plusSeconds(120)))))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void rejectsLongLivedOrEndlessToken() throws Exception {
        call(with(claims -> claims.expirationTime(Date.from(Instant.now().plusSeconds(3600)))))
                .andExpect(status().isUnauthorized());
        call(with(claims -> claims.expirationTime(null))).andExpect(status().isUnauthorized());
    }

    @Test
    void forbidsMissingOrNotAllowedScope() throws Exception {
        call(with(claims -> claims.claim("scope", null)))
                .andExpect(status().isForbidden())
                .andExpect(TestContracts.matchesCatalog());
        call(with(claims -> claims.claim("scope", "stock:reserve"))).andExpect(status().isForbidden());
    }

    private static String with(Consumer<JWTClaimsSet.Builder> changes) {
        return TestServiceTokens.token(TestServiceTokens.AUTH_KEYS, changes);
    }

    private ResultActions call(String token) throws Exception {
        return mvc.perform(get("/api/v1/brands").header("Authorization", "Bearer " + token));
    }
}
