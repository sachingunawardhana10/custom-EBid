
package com.customs.bidding_service.dto;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.entity.BidType;

import java.math.BigDecimal;
import java.time.LocalDateTime;
import java.util.UUID;

public record BidResponse(
        UUID id,
        UUID auctionId,
        UUID bidderId,
        BigDecimal amount,
        BidType bidType,
        BidStatus status,
        LocalDateTime createdAt
) {

    public static BidResponse fromEntity(Bid bid) {
        return new BidResponse(
                bid.getId(),
                bid.getAuctionId(),
                bid.getBidderId(),
                bid.getAmount(),
                bid.getBidType(),
                bid.getStatus(),
                bid.getCreatedAt()
        );
    }
}
