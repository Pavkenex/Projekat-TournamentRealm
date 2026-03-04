package com.gamehub.rewardservice.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.gamehub.rewardservice.dto.CreateWalletRequest;
import com.gamehub.rewardservice.repository.RewardDistributionRepository;
import com.gamehub.rewardservice.repository.RewardRepository;
import com.gamehub.rewardservice.repository.TransactionRepository;
import com.gamehub.rewardservice.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.hamcrest.Matchers.emptyString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.notNullValue;
import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class RewardControllerIT {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private TransactionRepository transactionRepository;

    @Autowired
    private RewardDistributionRepository rewardDistributionRepository;

    @Autowired
    private RewardRepository rewardRepository;

    @Autowired
    private WalletRepository walletRepository;

    @BeforeEach
    void setUp() {
        transactionRepository.deleteAll();
        rewardDistributionRepository.deleteAll();
        rewardRepository.deleteAll();
        walletRepository.deleteAll();
    }

    @Test
    void shouldReturnUnifiedValidationPayloadOnWalletCreation() throws Exception {
        CreateWalletRequest request = new CreateWalletRequest();
        request.setPlayerId(null);

        mockMvc.perform(post("/api/wallets")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", not(emptyString())))
                .andExpect(jsonPath("$.error", not(emptyString())))
                .andExpect(jsonPath("$.errors", notNullValue()))
                .andExpect(jsonPath("$.fieldErrors", notNullValue()));
    }

    @Test
    void shouldReturnUnifiedNotFoundPayloadWhenWalletMissing() throws Exception {
        mockMvc.perform(get("/api/wallets/player/{playerId}", 99999L))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message", not(emptyString())))
                .andExpect(jsonPath("$.error", not(emptyString())))
                .andExpect(jsonPath("$.status", is(400)));
    }
}
