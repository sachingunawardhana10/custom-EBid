
package com.customs.bidding_service.repository;

import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AutoBidRepository extends JpaRepository<AutoBid, UUID> {

    List<AutoBid> findByAuctionIdAndStatus(
            UUID auctionId,
            AutoBidStatus status
    );

    List<AutoBid> findByAuctionIdAndStatusOrderByCreatedAtAsc(
            UUID auctionId,
            AutoBidStatus status
    );

    Optional<AutoBid> findByAuctionIdAndBidderId(
            UUID auctionId,
            UUID bidderId
    );

    // Find an auto-bid configuration owned by a specific bidder.
    Optional<AutoBid> findByIdAndBidderId(
            UUID id,
            UUID bidderId
    );

    @Query("""
            SELECT DISTINCT a.auctionId
            FROM AutoBid a
            WHERE a.status = :status
            """)
    List<UUID> findDistinctAuctionIdsByStatus(
            @Param("status") AutoBidStatus status
    );
}
