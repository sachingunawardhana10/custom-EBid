
package com.customs.bidding_service.repository;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface BidRepository extends JpaRepository<Bid, UUID> {

    List<Bid> findByAuctionId(UUID auctionId);

    // Find the highest valid bid.
    // If amounts are equal, the earliest accepted bid wins.
    Optional<Bid> findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
            UUID auctionId,
            BidStatus status
    );

    // Find an existing bid using its idempotency key.
    Optional<Bid> findByAuctionIdAndIdempotencyKey(
            UUID auctionId,
            String idempotencyKey
    );

    // Find all auction IDs that contain valid bids.
    @Query("""
            SELECT DISTINCT b.auctionId
            FROM Bid b
            WHERE b.status = :status
            """)
    List<UUID> findDistinctAuctionIdsByStatus(
            @Param("status") BidStatus status
    );
}
