
package com.customs.bidding_service.service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.entity.BidType;
import com.customs.bidding_service.repository.AutoBidRepository;
import com.customs.bidding_service.repository.BidRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoBiddingEngineServiceTest {

    @Mock
    private AutoBidRepository autoBidRepository;

    @Mock
    private BidRepository bidRepository;

    @Mock
    private AuctionServiceClient auctionServiceClient;

    @InjectMocks
    private AutoBiddingEngineService autoBiddingEngineService;

    private UUID auctionId;
    private UUID normalBidderId;
    private UUID autoBidderId;

    @BeforeEach
    void setUp() {
        auctionId = UUID.randomUUID();
        normalBidderId = UUID.randomUUID();
        autoBidderId = UUID.randomUUID();
    }

    private AuctionServiceClient.AuctionDetails activeAuction() {
        Instant now = Instant.now();

        return new AuctionServiceClient.AuctionDetails(
                auctionId,
                "ACTIVE",
                new BigDecimal("1000"),
                new BigDecimal("1000"),
                now.minusSeconds(3600),
                now.plusSeconds(3600)
        );
    }

    // Test 1: Automatic bid should be placed
    // when the maximum amount allows it.
    @Test
    void shouldPlaceAutomaticBidWhenMaximumAllowsIt() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        Bid highestBid = new Bid();
        highestBid.setAuctionId(auctionId);
        highestBid.setBidderId(normalBidderId);
        highestBid.setAmount(new BigDecimal("25000"));
        highestBid.setStatus(BidStatus.VALID);

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDesc(
                        auctionId,
                        BidStatus.VALID
                ))
                .thenReturn(Optional.of(highestBid));

        AutoBid autoBid = new AutoBid();
        autoBid.setAuctionId(auctionId);
        autoBid.setBidderId(autoBidderId);
        autoBid.setMaximumAmount(new BigDecimal("30000"));
        autoBid.setStatus(AutoBidStatus.ACTIVE);

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId,
                AutoBidStatus.ACTIVE
        )).thenReturn(new ArrayList<>(List.of(autoBid)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("26000")) == 0
                        && bid.getBidType() == BidType.AUTOMATIC
                        && bid.getStatus() == BidStatus.VALID
                        && bid.getBidderId().equals(autoBidderId)
        ));
    }

    // Test 2: Automatic bid must not exceed
    // the configured maximum amount.
    @Test
    void shouldNotExceedMaximumAmount() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        Bid highestBid = new Bid();
        highestBid.setAuctionId(auctionId);
        highestBid.setBidderId(normalBidderId);
        highestBid.setAmount(new BigDecimal("29500"));
        highestBid.setStatus(BidStatus.VALID);

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDesc(
                        auctionId,
                        BidStatus.VALID
                ))
                .thenReturn(Optional.of(highestBid));

        AutoBid autoBid = new AutoBid();
        autoBid.setAuctionId(auctionId);
        autoBid.setBidderId(autoBidderId);
        autoBid.setMaximumAmount(new BigDecimal("30000"));
        autoBid.setStatus(AutoBidStatus.ACTIVE);

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId,
                AutoBidStatus.ACTIVE
        )).thenReturn(new ArrayList<>(List.of(autoBid)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));
    }

    // Test 3: First automatic bid should use starting price.
    @Test
    void shouldPlaceFirstAutomaticBidUsingStartingPrice() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDesc(
                        auctionId,
                        BidStatus.VALID
                ))
                .thenReturn(Optional.empty());

        AutoBid autoBid = new AutoBid();
        autoBid.setAuctionId(auctionId);
        autoBid.setBidderId(autoBidderId);
        autoBid.setMaximumAmount(new BigDecimal("5000"));
        autoBid.setStatus(AutoBidStatus.ACTIVE);

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId,
                AutoBidStatus.ACTIVE
        )).thenReturn(new ArrayList<>(List.of(autoBid)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("1000")) == 0
                        && bid.getBidType() == BidType.AUTOMATIC
                        && bid.getStatus() == BidStatus.VALID
                        && bid.getBidderId().equals(autoBidderId)
        ));
    }

    // Test 4: No automatic bid when auction is not active.
    @Test
    void shouldNotBidWhenAuctionIsNotActive() {

        Instant now = Instant.now();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "CLOSED",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        now.minusSeconds(3600),
                        now.plusSeconds(3600)
                ));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));

        verify(autoBidRepository, never())
                .findByAuctionIdAndStatus(any(), any());
    }

    // Test 5: No automatic bid before auction start time.
    @Test
    void shouldNotBidBeforeAuctionStartTime() {

        Instant now = Instant.now();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ACTIVE",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        now.plusSeconds(3600),
                        now.plusSeconds(7200)
                ));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));

        verify(bidRepository, never())
                .findTopByAuctionIdAndStatusOrderByAmountDesc(
                        any(),
                        any()
                );
    }

    // Test 6: No automatic bid after auction end time.
    @Test
    void shouldNotBidAfterAuctionEndTime() {

        Instant now = Instant.now();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(new AuctionServiceClient.AuctionDetails(
                        auctionId,
                        "ACTIVE",
                        new BigDecimal("1000"),
                        new BigDecimal("1000"),
                        now.minusSeconds(7200),
                        now.minusSeconds(3600)
                ));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));

        verify(bidRepository, never())
                .findTopByAuctionIdAndStatusOrderByAmountDesc(
                        any(),
                        any()
                );
    }

    // Test 7: Null auction ID should throw an exception.
    @Test
    void shouldRejectNullAuctionId() {

        assertThrows(
                IllegalArgumentException.class,
                () -> autoBiddingEngineService.processAutomaticBids(null)
        );

        verifyNoInteractions(
                auctionServiceClient,
                bidRepository,
                autoBidRepository
        );
    }
}
