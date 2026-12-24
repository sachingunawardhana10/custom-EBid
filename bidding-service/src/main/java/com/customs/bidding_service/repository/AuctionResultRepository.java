
package com.customs.bidding_service.repository;

import com.customs.bidding_service.entity.AuctionResult;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface AuctionResultRepository
        extends JpaRepository<AuctionResult, UUID> {

    Optional<AuctionResult> findByAuctionId(UUID auctionId);

    boolean existsByAuctionId(UUID auctionId);

    List<AuctionResult> findByWinnerEventSentFalse();
}
