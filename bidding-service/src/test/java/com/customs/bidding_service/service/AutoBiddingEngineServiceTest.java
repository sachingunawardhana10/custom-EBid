
package com.customs.bidding_service.service;

import com.customs.bidding_service.client.AuctionServiceClient;
import com.customs.bidding_service.entity.AutoBid;
import com.customs.bidding_service.entity.AutoBidStatus;
import com.customs.bidding_service.entity.Bid;
import com.customs.bidding_service.entity.BidStatus;
import com.customs.bidding_service.entity.BidType;
import com.customs.bidding_service.repository.AutoBidRepository;
import com.customs.bidding_service.repository.BidRepository;

import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.time.Instant;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AutoBiddingEngineServiceTest {

    @Mock
    private AutoBidRepository autoBidRepository;

    @Mock
    private BidRepository bidRepository;

    @Mock
    private AuctionServiceClient auctionServiceClient;

    @Mock
    private EntityManager entityManager;

    @Mock
    private Query nativeQuery;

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

        lenient().when(entityManager.createNativeQuery(anyString()))
                .thenReturn(nativeQuery);

        lenient().when(nativeQuery.setParameter(
                eq(1), eq(auctionId.toString())))
                .thenReturn(nativeQuery);

        lenient().when(nativeQuery.getResultList())
                .thenReturn(List.of());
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

    private Bid createBid(UUID bidderId, String amount) {

        Bid bid = new Bid();

        bid.setAuctionId(auctionId);
        bid.setBidderId(bidderId);
        bid.setAmount(new BigDecimal(amount));
        bid.setStatus(BidStatus.VALID);

        return bid;
    }

    private AutoBid createAutoBid(UUID bidderId, String maximumAmount) {

        AutoBid autoBid = new AutoBid();

        autoBid.setAuctionId(auctionId);
        autoBid.setBidderId(bidderId);
        autoBid.setMaximumAmount(new BigDecimal(maximumAmount));
        autoBid.setStatus(AutoBidStatus.ACTIVE);

        return autoBid;
    }

    // Test 1: Automatic bid should be placed when maximum allows it.
    @Test
    void shouldPlaceAutomaticBidWhenMaximumAllowsIt() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(normalBidderId, "25000")));

        AutoBid autoBid = createAutoBid(autoBidderId, "30000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBid)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("26000")) == 0
                        && bid.getBidType() == BidType.AUTOMATIC
                        && bid.getStatus() == BidStatus.VALID
                        && bid.getBidderId().equals(autoBidderId)
        ));
    }

    // Test 2: Automatic bid must not exceed the configured maximum.
    @Test
    void shouldNotExceedMaximumAmount() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(normalBidderId, "29500")));

        AutoBid autoBid = createAutoBid(autoBidderId, "30000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBid)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));
    }

    // Test 3: First automatic bid should use starting price.
    @Test
    void shouldPlaceFirstAutomaticBidUsingStartingPrice() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.empty());

        AutoBid autoBid = createAutoBid(autoBidderId, "5000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBid)));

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
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        any(), any());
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
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        any(), any());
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
                autoBidRepository,
                entityManager
        );
    }

    // Test 8: Two auto-bidders compete.
    // A maximum = 30,000.
    // B maximum = 35,000.
    // Current highest = 25,000.
    // Minimum increment = 1,000.
    // B should bid 31,000, not 35,000.
    @Test
    void shouldPlaceMinimumRequiredBidWhenTwoAutoBiddersCompete() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(normalBidderId, "25000")));

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "35000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBidA, autoBidB)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("31000")) == 0
                        && bid.getBidType() == BidType.AUTOMATIC
                        && bid.getStatus() == BidStatus.VALID
                        && bid.getBidderId().equals(bidderB)
        ));
    }

    // Test 9: Leading auto-bidder should raise their bid
    // when their current highest bid is below the competing maximum + increment.
    @Test
    void shouldRaiseLeadingAutoBiddersBidToMinimumRequiredAmount() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(bidderB, "25000")));

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "35000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBidA, autoBidB)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("31000")) == 0
                        && bid.getBidderId().equals(bidderB)
                        && bid.getBidType() == BidType.AUTOMATIC
                        && bid.getStatus() == BidStatus.VALID
        ));
    }

    // Test 10: Do not place another bid if the leading auto-bidder
    // has already reached the minimum required amount.
    @Test
    void shouldNotPlaceAnotherBidWhenLeadingAutoBidderAlreadyHasRequiredAmount() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(bidderB, "31000")));

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "35000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBidA, autoBidB)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));
    }

    // Test 11: Losing auto-bidder becomes EXHAUSTED.
    @Test
    void shouldMarkLosingAutoBidderAsExhausted() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(normalBidderId, "25000")));

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "35000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBidA, autoBidB)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("31000")) == 0
                        && bid.getBidderId().equals(bidderB)
                        && bid.getBidType() == BidType.AUTOMATIC
        ));

        verify(autoBidRepository).save(autoBidA);

        assertEquals(
                AutoBidStatus.EXHAUSTED,
                autoBidA.getStatus()
        );

        assertEquals(
                AutoBidStatus.ACTIVE,
                autoBidB.getStatus()
        );
    }

    // Test 12: Auto-bidder becomes EXHAUSTED when
    // the next required bid exceeds their own maximum.
    @Test
    void shouldExhaustAutoBidderWhenNextBidExceedsMaximum() {

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(normalBidderId, "29500")));

        AutoBid autoBid = createAutoBid(autoBidderId, "30000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(List.of(autoBid)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository, never()).save(any(Bid.class));

        verify(autoBidRepository).save(autoBid);

        assertEquals(
                AutoBidStatus.EXHAUSTED,
                autoBid.getStatus()
        );
    }

    // Test 13: Three auto-bidders compete.
    // A maximum = 30,000.
    // B maximum = 35,000.
    // C maximum = 40,000.
    // Current highest = 25,000.
    // Minimum increment = 1,000.
    // C should win with 36,000.
    @Test
    void shouldDetermineCorrectWinnerWhenThreeAutoBiddersCompete() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();
        UUID bidderC = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(normalBidderId, "25000")));

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "35000");
        AutoBid autoBidC = createAutoBid(bidderC, "40000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(
                        List.of(autoBidA, autoBidB, autoBidC)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        ArgumentCaptor<Bid> bidCaptor =
                ArgumentCaptor.forClass(Bid.class);

        verify(bidRepository, times(11)).save(bidCaptor.capture());

        List<Bid> savedBids = bidCaptor.getAllValues();

        List<String> expectedAmounts = List.of(
                "26000", "27000", "28000", "29000", "30000",
                "31000", "32000", "33000", "34000", "35000", "36000"
        );

        List<UUID> expectedBidders = List.of(
                bidderC, bidderB, bidderC, bidderB, bidderC,
                bidderB, bidderC, bidderB, bidderC, bidderB, bidderC
        );

        assertEquals(11, savedBids.size());

        for (int i = 0; i < savedBids.size(); i++) {

            assertEquals(
                    0,
                    savedBids.get(i).getAmount()
                            .compareTo(new BigDecimal(expectedAmounts.get(i))),
                    "Incorrect bid amount at sequence " + (i + 1)
            );

            assertEquals(
                    expectedBidders.get(i),
                    savedBids.get(i).getBidderId(),
                    "Incorrect bidder at sequence " + (i + 1)
            );

            assertEquals(BidType.AUTOMATIC, savedBids.get(i).getBidType());
            assertEquals(BidStatus.VALID, savedBids.get(i).getStatus());
        }

        assertEquals(AutoBidStatus.EXHAUSTED, autoBidA.getStatus());
        assertEquals(AutoBidStatus.EXHAUSTED, autoBidB.getStatus());
        assertEquals(AutoBidStatus.ACTIVE, autoBidC.getStatus());

        verify(autoBidRepository).save(autoBidA);
        verify(autoBidRepository).save(autoBidB);
    }

    // Test 14: An auto-bidder must not bid against their own normal bid.
    @Test
    void shouldNotPlaceAutomaticBidAgainstOwnNormalBid() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(bidderA, "25000")));

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "35000");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(
                        List.of(autoBidA, autoBidB)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        ArgumentCaptor<Bid> bidCaptor =
                ArgumentCaptor.forClass(Bid.class);

        verify(bidRepository, times(6)).save(bidCaptor.capture());

        List<Bid> savedBids = bidCaptor.getAllValues();

        assertEquals(
                bidderB,
                savedBids.get(0).getBidderId(),
                "A must not bid against their own normal bid."
        );

        assertEquals(
                0,
                savedBids.get(0).getAmount()
                        .compareTo(new BigDecimal("26000"))
        );

        List<String> expectedAmounts = List.of(
                "26000", "27000", "28000", "29000", "30000", "31000"
        );

        List<UUID> expectedBidders = List.of(
                bidderB, bidderA, bidderB, bidderA, bidderB, bidderB
        );

        for (int i = 0; i < savedBids.size(); i++) {

            assertEquals(
                    0,
                    savedBids.get(i).getAmount()
                            .compareTo(new BigDecimal(expectedAmounts.get(i))),
                    "Incorrect amount at sequence " + (i + 1)
            );

            assertEquals(
                    expectedBidders.get(i),
                    savedBids.get(i).getBidderId(),
                    "Incorrect bidder at sequence " + (i + 1)
            );

            assertEquals(BidType.AUTOMATIC, savedBids.get(i).getBidType());
            assertEquals(BidStatus.VALID, savedBids.get(i).getStatus());
        }

        assertEquals(AutoBidStatus.EXHAUSTED, autoBidA.getStatus());
        assertEquals(AutoBidStatus.ACTIVE, autoBidB.getStatus());

        verify(autoBidRepository).save(autoBidA);
    }

    // Test 15: Handle a non-round competing maximum correctly.
    @Test
    void shouldCalculateCorrectBidForNonRoundCompetingMaximum() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.of(createBid(bidderA, "30000")));

        AutoBid autoBidA = createAutoBid(bidderA, "40000");
        AutoBid autoBidB = createAutoBid(bidderB, "30500");

        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(
                        List.of(autoBidA, autoBidB)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        verify(bidRepository).save(argThat(bid ->
                bid.getAmount().compareTo(new BigDecimal("31000")) == 0
                        && bid.getBidderId().equals(bidderA)
                        && bid.getBidType() == BidType.AUTOMATIC
                        && bid.getStatus() == BidStatus.VALID
        ));
    }

    // Test 16: When two auto-bidders have equal maximum amounts,
    // the earlier-created configuration must receive priority.
    @Test
    void shouldGivePriorityToEarlierAutoBidWhenMaximumAmountsAreEqual() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.empty());

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "30000");

        // Set deterministic creation timestamps.
        LocalDateTime earlierTime =
                LocalDateTime.of(2026, 1, 1, 10, 0);

        LocalDateTime laterTime =
                LocalDateTime.of(2026, 1, 1, 11, 0);

        ReflectionTestUtils.setField(
                autoBidA, "createdAt", earlierTime);

        ReflectionTestUtils.setField(
                autoBidB, "createdAt", laterTime);

        // Intentionally provide the later configuration first.
        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(
                        List.of(autoBidB, autoBidA)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        ArgumentCaptor<Bid> bidCaptor =
                ArgumentCaptor.forClass(Bid.class);

        verify(bidRepository, atLeastOnce()).save(bidCaptor.capture());

        List<Bid> savedBids = bidCaptor.getAllValues();

        // The earlier-created AutoBid must place the first bid.
        assertEquals(
                bidderA,
                savedBids.get(0).getBidderId(),
                "Earlier-created auto-bid configuration must receive priority."
        );

        assertEquals(
                0,
                savedBids.get(0).getAmount()
                        .compareTo(new BigDecimal("1000")),
                "The first automatic bid must use the starting price."
        );

        assertEquals(BidType.AUTOMATIC, savedBids.get(0).getBidType());
        assertEquals(BidStatus.VALID, savedBids.get(0).getStatus());
    }
        // Test 17: Equal maximum and creation time must use ID as a deterministic fallback.
    @Test
    void shouldUseIdAsTieBreakerWhenMaximumAndCreatedAtAreEqual() {

        UUID bidderA = UUID.randomUUID();
        UUID bidderB = UUID.randomUUID();

        when(auctionServiceClient.getAuctionDetails(auctionId))
                .thenReturn(activeAuction());

        when(bidRepository
                .findTopByAuctionIdAndStatusOrderByAmountDescCreatedAtAsc(
                        auctionId, BidStatus.VALID))
                .thenReturn(Optional.empty());

        AutoBid autoBidA = createAutoBid(bidderA, "30000");
        AutoBid autoBidB = createAutoBid(bidderB, "30000");

        LocalDateTime sameTime =
                LocalDateTime.of(2026, 1, 1, 10, 0);

        UUID smallerId =
                UUID.fromString("00000000-0000-0000-0000-000000000001");

        UUID largerId =
                UUID.fromString("00000000-0000-0000-0000-000000000002");

        ReflectionTestUtils.setField(autoBidA, "id", smallerId);
        ReflectionTestUtils.setField(autoBidB, "id", largerId);

        ReflectionTestUtils.setField(autoBidA, "createdAt", sameTime);
        ReflectionTestUtils.setField(autoBidB, "createdAt", sameTime);

        // Intentionally provide the larger ID first.
        when(autoBidRepository.findByAuctionIdAndStatus(
                auctionId, AutoBidStatus.ACTIVE))
                .thenReturn(new ArrayList<>(
                        List.of(autoBidB, autoBidA)));

        autoBiddingEngineService.processAutomaticBids(auctionId);

        ArgumentCaptor<Bid> bidCaptor =
                ArgumentCaptor.forClass(Bid.class);

        verify(bidRepository, atLeastOnce()).save(bidCaptor.capture());

        assertEquals(
                bidderA,
                bidCaptor.getAllValues().get(0).getBidderId(),
                "Smaller AutoBid ID must receive priority when maximum and createdAt are equal."
        );
    }
}
