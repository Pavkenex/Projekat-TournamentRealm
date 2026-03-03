package com.gamehub.rewardservice.service;

import com.gamehub.rewardservice.dto.CreateWalletRequest;
import com.gamehub.rewardservice.dto.WalletResponse;
import com.gamehub.rewardservice.entity.Wallet;
import com.gamehub.rewardservice.repository.WalletRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@ActiveProfiles("test")
@Transactional
class WalletServiceTest {

    @Autowired
    private WalletService walletService;

    @Autowired
    private WalletRepository walletRepository;

    @BeforeEach
    void setUp() {
        walletRepository.deleteAll();
    }

    @Test
    void shouldCreateWalletWithZeroBalance() {
        // Given
        CreateWalletRequest request = new CreateWalletRequest();
        request.setPlayerId(1L);

        // When
        WalletResponse response = walletService.createWallet(request);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getId()).isNotNull();
        assertThat(response.getPlayerId()).isEqualTo(1L);
        assertThat(response.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);

        // Verify wallet exists in database
        Wallet savedWallet = walletRepository.findById(response.getId()).orElse(null);
        assertThat(savedWallet).isNotNull();
        assertThat(savedWallet.getPlayerId()).isEqualTo(1L);
        assertThat(savedWallet.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldGetWalletByPlayerId() {
        // Given
        CreateWalletRequest request = new CreateWalletRequest();
        request.setPlayerId(1L);
        walletService.createWallet(request);

        // When
        WalletResponse response = walletService.getWalletByPlayerId(1L);

        // Then
        assertThat(response).isNotNull();
        assertThat(response.getPlayerId()).isEqualTo(1L);
        assertThat(response.getBalance()).isEqualByComparingTo(BigDecimal.ZERO);
    }

    @Test
    void shouldThrowExceptionWhenWalletNotFound() {
        // When / Then
        assertThatThrownBy(() -> walletService.getWalletByPlayerId(999L))
                .isInstanceOf(com.gamehub.rewardservice.exception.WalletException.class)
                .hasMessageContaining("Wallet not found");
    }

    @Test
    void shouldPreventDuplicateWalletForSamePlayer() {
        // Given
        CreateWalletRequest request = new CreateWalletRequest();
        request.setPlayerId(1L);
        walletService.createWallet(request);

        // When / Then
        assertThatThrownBy(() -> walletService.createWallet(request))
                .isInstanceOf(com.gamehub.rewardservice.exception.WalletException.class)
                .hasMessageContaining("already exists");
    }
}
