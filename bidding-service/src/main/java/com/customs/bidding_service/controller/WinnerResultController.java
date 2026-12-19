
package com.customs.bidding_service.controller;

import com.customs.bidding_service.dto.AuctionResultResponse;
import com.customs.bidding_service.entity.AuctionResult;
import com.customs.bidding_service.service.WinnerDeterminationService;

import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.UUID;

@RestController
@RequestMapping("/api/auctions")
public class WinnerResultController {

    private final WinnerDeterminationService winnerDeterminationService;

    public WinnerResultController(
            WinnerDeterminationService winnerDeterminationService
    ) {
        this.winnerDeterminationService = winnerDeterminationService;
    }

    @GetMapping("/{auctionId}/result")
    public ResponseEntity<AuctionResultResponse> getAuctionResult(
            @PathVariable UUID auctionId
    ) {

        AuctionResult result =
                winnerDeterminationService.determineWinner(auctionId);

        return ResponseEntity.ok(
                AuctionResultResponse.from(result)
        );
    }
}
