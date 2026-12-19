
package com.customs.bidding_service.dto;

import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.entity.AuctionResultStatus;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record AuctionResultResponse(
        UUID auctionId,
        UUID winnerId,
        UUID winningBidId,
        BigDecimal winningAmount,
        AuctionResultStatus status,
        LocalDateTime createdAt
) {

    public static AuctionResultResponse from(AuctionResult result) {

        return new AuctionResultResponse(
                result.getAuctionId(),
                result.getWinnerId(),
                result.getWinningBidId(),
                result.getWinningAmount(),
                result.getStatus(),
                result.getCreatedAt()
        );
    }
}
