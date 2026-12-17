
package com.customs.bidding_service.controller;

import com.customs.bidding_service.dto.AutoBidRequest;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.service.AutoBidService;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

@RestController
@RequestMapping("/api/auto-bids")
public class AutoBidController {

    private final AutoBidService autoBidService;

    public AutoBidController(AutoBidService autoBidService) {
        this.autoBidService = autoBidService;
    }

    @PostMapping
    public ResponseEntity<?> createAutoBid(
            @RequestBody AutoBidRequest request) {

        try {
            AutoBid savedAutoBid =
                    autoBidService.createOrUpdateAutoBid(request);

            return ResponseEntity
                    .status(HttpStatus.CREATED)
                    .body(Map.of(
                            "message", "Automatic bid configuration saved successfully.",
                            "id", savedAutoBid.getId()
                    ));

        } catch (IllegalArgumentException e) {
            return ResponseEntity
                    .badRequest()
                    .body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> cancelAutoBid(
            @PathVariable UUID id) {

        try {
            autoBidService.cancelAutoBid(id);

            return ResponseEntity.ok(
                    Map.of(
                            "message",
                            "Automatic bidding configuration cancelled successfully."
                    )
            );

        } catch (IllegalArgumentException e) {
            return ResponseEntity
                    .status(HttpStatus.NOT_FOUND)
                    .body(Map.of("error", e.getMessage()));
        }
    }
}
