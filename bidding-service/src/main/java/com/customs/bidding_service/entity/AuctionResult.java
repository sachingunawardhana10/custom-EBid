
package com.customs.bidding_service.entity;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

@Entity
@Table(
    name = "auction_results",
    uniqueConstraints = {
        @UniqueConstraint(
            name = "uk_auction_result_auction_id",
            columnNames = {"auction_id"}
        )
    }
)
public class AuctionResult {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @Column(name = "auction_id", nullable = false)
    private UUID auctionId;

    @Column(name = "winner_id", nullable = false)
    private UUID winnerId;

    @Column(name = "winning_bid_id", nullable = false)
    private UUID winningBidId;

    @Column(
        name = "winning_amount",
        nullable = false,
        precision = 19,
        scale = 2
    )
    private BigDecimal winningAmount;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false)
    private AuctionResultStatus status =
            AuctionResultStatus.PENDING_PAYMENT;

    @Column(name = "created_at", nullable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    // Tracks whether the winner-declared Kafka event was successfully published.
    @Column(name = "winner_event_sent", nullable = false)
    private boolean winnerEventSent = false;

    public AuctionResult() {
    }

    public UUID getId() {
        return id;
    }

    public UUID getAuctionId() {
        return auctionId;
    }

    public void setAuctionId(UUID auctionId) {
        this.auctionId = auctionId;
    }

    public UUID getWinnerId() {
        return winnerId;
    }

    public void setWinnerId(UUID winnerId) {
        this.winnerId = winnerId;
    }

    public UUID getWinningBidId() {
        return winningBidId;
    }

    public void setWinningBidId(UUID winningBidId) {
        this.winningBidId = winningBidId;
    }

    public BigDecimal getWinningAmount() {
        return winningAmount;
    }

    public void setWinningAmount(BigDecimal winningAmount) {
        this.winningAmount = winningAmount;
    }

    public AuctionResultStatus getStatus() {
        return status;
    }

    public void setStatus(AuctionResultStatus status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public boolean isWinnerEventSent() {
        return winnerEventSent;
    }

    public void setWinnerEventSent(boolean winnerEventSent) {
        this.winnerEventSent = winnerEventSent;
    }
}
