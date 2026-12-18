package lk.customsebid.auction.controller;

import lk.customsebid.auction.dto.AuctionRequest;
import lk.customsebid.auction.dto.AuctionResponse;
import lk.customsebid.auction.service.AuctionService;

import jakarta.validation.Valid;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {

    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    // Create a new auction
    @PostMapping
    public ResponseEntity<AuctionResponse> createAuction(
            @Valid @RequestBody AuctionRequest request) {

        // Temporary creator ID until JWT authentication is integrated
        UUID createdBy = UUID.fromString(
                "00000000-0000-0000-0000-000000000001"
        );

        AuctionResponse response =
                auctionService.createAuction(request, createdBy);

        return ResponseEntity
                .status(HttpStatus.CREATED)
                .body(response);
    }

    // Retrieve all auctions
    @GetMapping
    public ResponseEntity<List<AuctionResponse>> getAllAuctions() {

        return ResponseEntity.ok(
                auctionService.getAllAuctions()
        );
    }

    // Retrieve an auction by ID
    @GetMapping("/{id}")
    public ResponseEntity<AuctionResponse> getAuctionById(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                auctionService.getAuctionById(id)
        );
    }

    // Update an existing auction
    @PutMapping("/{id}")
    public ResponseEntity<AuctionResponse> updateAuction(
            @PathVariable UUID id,
            @Valid @RequestBody AuctionRequest request) {

        return ResponseEntity.ok(
                auctionService.updateAuction(id, request)
        );
    }

    // Start a scheduled auction
    @PostMapping("/{id}/start")
    public ResponseEntity<AuctionResponse> startAuction(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                auctionService.startAuction(id)
        );
    }

    // End an active auction
    @PostMapping("/{id}/end")
    public ResponseEntity<AuctionResponse> endAuction(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                auctionService.endAuction(id)
        );
    }

    // Cancel an auction
    @PostMapping("/{id}/cancel")
    public ResponseEntity<AuctionResponse> cancelAuction(
            @PathVariable UUID id) {

        return ResponseEntity.ok(
                auctionService.cancelAuction(id)
        );
    }
}
