
package com.customs.bidding_service.event;

import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.repository.AuctionResultRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.Mock;
import org.mockito.InjectMocks;
import org.mockito.junit.jupiter.MockitoExtension;

import org.springframework.kafka.core.KafkaTemplate;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class WinnerDeclaredPublisherTest {

    @Mock
    private KafkaTemplate<String, WinnerDeclaredEvent> kafkaTemplate;

    @Mock
    private AuctionResultRepository auctionResultRepository;

    @InjectMocks
    private WinnerDeclaredPublisher winnerDeclaredPublisher;

    private AuctionResult auctionResult;
    private UUID auctionId;
    private UUID winnerId;
    private UUID winningBidId;

    @BeforeEach
    void setUp() {

        auctionId = UUID.randomUUID();
        winnerId = UUID.randomUUID();
        winningBidId = UUID.randomUUID();

        auctionResult = new AuctionResult();

        auctionResult.setAuctionId(auctionId);
        auctionResult.setWinnerId(winnerId);
        auctionResult.setWinningBidId(winningBidId);
        auctionResult.setWinningAmount(new BigDecimal("25000.00"));
    }

    @Test
    void shouldPublishPendingWinnerSuccessfully() {

        when(auctionResultRepository.findByWinnerEventSentFalse())
                .thenReturn(List.of(auctionResult));

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                any(WinnerDeclaredEvent.class)
        )).thenReturn(CompletableFuture.completedFuture(null));

        winnerDeclaredPublisher.publishPendingWinners();

        assertTrue(auctionResult.isWinnerEventSent());

        verify(kafkaTemplate).send(
                eq(KafkaTopics.WINNER_DECLARED),
                eq(auctionId.toString()),
                eq(WinnerDeclaredEvent.from(auctionResult))
        );
    }

    @Test
    void shouldKeepWinnerEventUnsentWhenKafkaPublishingFails() {

        when(auctionResultRepository.findByWinnerEventSentFalse())
                .thenReturn(List.of(auctionResult));

        when(kafkaTemplate.send(
                anyString(),
                anyString(),
                any(WinnerDeclaredEvent.class)
        )).thenReturn(
                CompletableFuture.failedFuture(
                        new RuntimeException("Kafka is unavailable")
                )
        );

        winnerDeclaredPublisher.publishPendingWinners();

        assertFalse(auctionResult.isWinnerEventSent());

        verify(kafkaTemplate).send(
                eq(KafkaTopics.WINNER_DECLARED),
                eq(auctionId.toString()),
                any(WinnerDeclaredEvent.class)
        );
    }

    @Test
    void shouldNotPublishWhenThereAreNoPendingWinners() {

        when(auctionResultRepository.findByWinnerEventSentFalse())
                .thenReturn(List.of());

        winnerDeclaredPublisher.publishPendingWinners();

        verifyNoInteractions(kafkaTemplate);
    }
}
