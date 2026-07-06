package com.example.genesis;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.util.Map;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.assertj.core.api.Assertions.assertThat;

/**
 * End-to-end checks of the security-relevant behaviour:
 *  - register + login issue a usable token
 *  - an authenticated caller can read THEIR OWN wallet
 *  - a caller CANNOT read another user's wallet by id (IDOR is blocked -> 404)
 *  - no token -> 401
 *
 * These assertions are what make the repo a portfolio piece: the pipeline
 * enforces the gates, and the tests prove the app behaves securely.
 */
@SpringBootTest
@AutoConfigureMockMvc
@TestPropertySource(properties = {
        "app.jwt.secret=test-signing-secret-please-change-32bytes-min"
})
class WalletApiIntegrationTest {

    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void ownerCanReadOwnWallet_butNotSomeoneElses() throws Exception {
        register("alice_test", "correct-horse-battery");
        register("bob_test", "correct-horse-battery");

        String aliceToken = login("alice_test", "correct-horse-battery");
        String bobToken = login("bob_test", "correct-horse-battery");

        // Bob reads his own wallet id
        long bobWalletId = walletId(bobToken);

        // Alice can read her own wallet
        mvc.perform(get("/api/wallet/me").header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isOk());

        // Alice tries to read Bob's wallet by id -> IDOR blocked -> 404 (not 403)
        mvc.perform(get("/api/wallet/" + bobWalletId)
                        .header("Authorization", "Bearer " + aliceToken))
                .andExpect(status().isNotFound());
    }

    @Test
    void noToken_isUnauthorized() throws Exception {
        mvc.perform(get("/api/wallet/me")).andExpect(status().isUnauthorized());
    }

    @Test
    void forgedUnsignedToken_isRejected() throws Exception {
        // header.payload with no valid signature - must NOT authenticate.
        String forged = "eyJhbGciOiJub25lIn0."
                + "eyJzdWIiOiIxIiwidXNlcm5hbWUiOiJhZG1pbiJ9.";
        mvc.perform(get("/api/wallet/me").header("Authorization", "Bearer " + forged))
                .andExpect(status().isUnauthorized());
    }

    // ---- helpers ----

    private void register(String username, String password) throws Exception {
        String body = json.writeValueAsString(Map.of("username", username, "password", password));
        mvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isCreated());
    }

    private String login(String username, String password) throws Exception {
        String body = json.writeValueAsString(Map.of("username", username, "password", password));
        MvcResult res = mvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON).content(body))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = json.readTree(res.getResponse().getContentAsString());
        String token = node.get("accessToken").asText();
        assertThat(token).isNotBlank();
        return token;
    }

    private long walletId(String token) throws Exception {
        MvcResult res = mvc.perform(get("/api/wallet/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn();
        JsonNode node = json.readTree(res.getResponse().getContentAsString());
        return node.get("walletId").asLong();
    }
}
