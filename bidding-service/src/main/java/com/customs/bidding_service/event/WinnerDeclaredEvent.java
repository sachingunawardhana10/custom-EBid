
package com.customs.bidding_service.event;

import com.customs.bidding_service.entity.AuctionResult;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;
import java.util.UUID;

public record WinnerDeclaredEvent(

        @JsonProperty("auction_id")
        UUID auctionId,

        @JsonProperty("winner_id")
        UUID winnerId,

        @JsonProperty("winning_bid_id")
        UUID winningBidId,

        @JsonProperty("winning_amount")
        BigDecimal winningAmount

) {

    public static WinnerDeclaredEvent from(AuctionResult result) {
        return new WinnerDeclaredEvent(
                result.getAuctionId(),
                result.getWinnerId(),
                result.getWinningBidId(),
                result.getWinningAmount()
        );
    }
}
