
package com.customs.bidding_service;

import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.repository.BidRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.domain.PageRequest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest
@ActiveProfiles("mock-auction")
@Transactional(readOnly = true)
class BidRepositoryReadOnlyTest {

    @Autowired
    private BidRepository bidRepository;

    @Test
    void shouldReadExistingBidsWithoutChangingDatabase() {

        long totalBidsBefore = bidRepository.count();

        List<Bid> bids = bidRepository
                .findAll(PageRequest.of(0, 10))
                .getContent();

        long totalBidsAfter = bidRepository.count();

        // Verify that the repository returns a valid result
        assertNotNull(bids);

        // Verify that the result does not exceed the requested page size
        assertTrue(bids.size() <= 10);

        // Verify that the database record count remains unchanged
        assertTrue(totalBidsBefore == totalBidsAfter);

        // Verify that returned bids contain valid data
        for (Bid bid : bids) {
            assertNotNull(bid.getId());
            assertNotNull(bid.getAuctionId());
            assertNotNull(bid.getBidderId());
            assertNotNull(bid.getAmount());
            assertNotNull(bid.getStatus());
        }

        System.out.println("\n========== DATABASE READ-ONLY CHECK ==========");
        System.out.println("Total bids before: " + totalBidsBefore);
        System.out.println("Total bids after: " + totalBidsAfter);
        System.out.println("Bids retrieved: " + bids.size());
        System.out.println("Read-only repository test: SUCCESS");
        System.out.println("==============================================\n");
    }
}
