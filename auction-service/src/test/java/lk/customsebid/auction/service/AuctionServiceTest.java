package lk.customsebid.auction.service;

import lk.customsebid.auction.dto.AuctionRequest;
import lk.customsebid.auction.dto.AuctionResponse;
import lk.customsebid.auction.entity.Auction;
import lk.customsebid.auction.entity.Item;
import lk.customsebid.auction.enums.AuctionStatus;
import lk.customsebid.auction.enums.ItemStatus;
import lk.customsebid.auction.exception.AuctionNotFoundException;
import lk.customsebid.auction.exception.ItemNotFoundException;
import lk.customsebid.auction.exception.ItemOperationException;
import lk.customsebid.auction.repository.AuctionRepository;
import lk.customsebid.auction.repository.ItemRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuctionServiceTest {

    @Mock
    private AuctionRepository auctionRepository;

    @Mock
    private ItemRepository itemRepository;

    @InjectMocks
    private AuctionService auctionService;

    private UUID auctionId;
    private UUID itemId;
    private UUID createdBy;

    private Auction auction;
    private Item item;
    private AuctionRequest auctionRequest;

    @BeforeEach
    void setUp() {

        auctionId = UUID.randomUUID();
        itemId = UUID.randomUUID();
        createdBy = UUID.randomUUID();

        item = new Item();
        item.setId(itemId);
        item.setTitle("Office Chair");
        item.setStartingPrice(new BigDecimal("18000.00"));
        item.setStatus(ItemStatus.AVAILABLE);

        auction = new Auction();
        auction.setItemId(itemId);
        auction.setStartingPrice(new BigDecimal("18000.00"));
        auction.setMinimumIncrement(new BigDecimal("500.00"));
        auction.setStartTime(Instant.now().plusSeconds(3600));
        auction.setEndTime(Instant.now().plusSeconds(7200));
        auction.setStatus(AuctionStatus.SCHEDULED);
        auction.setCreatedBy(createdBy);

        auctionRequest = new AuctionRequest(
                itemId,
                new BigDecimal("18000.00"),
                new BigDecimal("500.00"),
                Instant.now().plusSeconds(3600),
                Instant.now().plusSeconds(7200)
        );
    }

    // CREATE AUCTION

    @Test
    void createAuction_shouldCreateAuctionAndAssignItem() {

        when(itemRepository.findByIdForUpdate(itemId))
                .thenReturn(Optional.of(item));

        when(auctionRepository.save(any(Auction.class)))
                .thenAnswer(invocation -> {
                    Auction savedAuction = invocation.getArgument(0);
                    return savedAuction;
                });

        AuctionResponse response =
                auctionService.createAuction(auctionRequest, createdBy);

        assertNotNull(response);
        assertEquals(itemId, response.itemId());
        assertEquals(AuctionStatus.SCHEDULED, response.status());
        assertEquals(createdBy, response.createdBy());

        assertEquals(ItemStatus.ASSIGNED_TO_AUCTION, item.getStatus());

        verify(auctionRepository).save(any(Auction.class));
        verify(itemRepository).save(item);
    }

    @Test
    void createAuction_shouldThrowExceptionWhenItemNotFound() {

        when(itemRepository.findByIdForUpdate(itemId))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> auctionService.createAuction(auctionRequest, createdBy)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void createAuction_shouldThrowExceptionWhenItemIsNotAvailable() {

        item.setStatus(ItemStatus.INACTIVE);

        when(itemRepository.findByIdForUpdate(itemId))
                .thenReturn(Optional.of(item));

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.createAuction(auctionRequest, createdBy)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void createAuction_shouldRejectEndTimeBeforeStartTime() {

        AuctionRequest invalidRequest = new AuctionRequest(
                itemId,
                new BigDecimal("18000.00"),
                new BigDecimal("500.00"),
                Instant.now().plusSeconds(7200),
                Instant.now().plusSeconds(3600)
        );

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.createAuction(invalidRequest, createdBy)
        );

        verifyNoInteractions(itemRepository, auctionRepository);
    }

    @Test
    void createAuction_shouldRejectStartTimeInPast() {

        AuctionRequest invalidRequest = new AuctionRequest(
                itemId,
                new BigDecimal("18000.00"),
                new BigDecimal("500.00"),
                Instant.now().minusSeconds(7200),
                Instant.now().minusSeconds(3600)
        );

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.createAuction(invalidRequest, createdBy)
        );

        verifyNoInteractions(itemRepository, auctionRepository);
    }

    // RETRIEVE AUCTIONS

    @Test
    void getAllAuctions_shouldReturnAllAuctions() {

        when(auctionRepository.findAll())
                .thenReturn(List.of(auction));

        List<AuctionResponse> response =
                auctionService.getAllAuctions();

        assertEquals(1, response.size());
        assertEquals(itemId, response.get(0).itemId());
        assertEquals(AuctionStatus.SCHEDULED, response.get(0).status());

        verify(auctionRepository).findAll();
    }

    @Test
    void getAllAuctions_shouldReturnEmptyListWhenNoAuctionsExist() {

        when(auctionRepository.findAll())
                .thenReturn(List.of());

        List<AuctionResponse> response =
                auctionService.getAllAuctions();

        assertTrue(response.isEmpty());
    }

    @Test
    void getAuctionById_shouldReturnAuctionWhenFound() {

        when(auctionRepository.findById(auctionId))
                .thenReturn(Optional.of(auction));

        AuctionResponse response =
                auctionService.getAuctionById(auctionId);

        assertNotNull(response);
        assertEquals(itemId, response.itemId());
        assertEquals(AuctionStatus.SCHEDULED, response.status());
    }

    @Test
    void getAuctionById_shouldThrowExceptionWhenNotFound() {

        when(auctionRepository.findById(auctionId))
                .thenReturn(Optional.empty());

        assertThrows(
                AuctionNotFoundException.class,
                () -> auctionService.getAuctionById(auctionId)
        );
    }

    // UPDATE AUCTION

    @Test
    void updateAuction_shouldUpdateScheduledAuction() {

        when(auctionRepository.findById(auctionId))
                .thenReturn(Optional.of(auction));

        when(auctionRepository.save(any(Auction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuctionRequest updatedRequest = new AuctionRequest(
                itemId,
                new BigDecimal("20000.00"),
                new BigDecimal("1000.00"),
                Instant.now().plusSeconds(5000),
                Instant.now().plusSeconds(10000)
        );

        AuctionResponse response =
                auctionService.updateAuction(auctionId, updatedRequest);

        assertEquals(new BigDecimal("20000.00"), response.startingPrice());
        assertEquals(new BigDecimal("1000.00"), response.minimumIncrement());
        assertEquals(AuctionStatus.SCHEDULED, response.status());

        verify(auctionRepository).save(auction);
    }

    @Test
    void updateAuction_shouldThrowExceptionWhenAuctionNotFound() {

        when(auctionRepository.findById(auctionId))
                .thenReturn(Optional.empty());

        assertThrows(
                AuctionNotFoundException.class,
                () -> auctionService.updateAuction(auctionId, auctionRequest)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void updateAuction_shouldRejectChangingItemId() {

        when(auctionRepository.findById(auctionId))
                .thenReturn(Optional.of(auction));

        AuctionRequest invalidRequest = new AuctionRequest(
                UUID.randomUUID(),
                new BigDecimal("20000.00"),
                new BigDecimal("1000.00"),
                Instant.now().plusSeconds(5000),
                Instant.now().plusSeconds(10000)
        );

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.updateAuction(auctionId, invalidRequest)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void updateAuction_shouldRejectUpdatingActiveAuction() {

        auction.setStatus(AuctionStatus.ACTIVE);

        when(auctionRepository.findById(auctionId))
                .thenReturn(Optional.of(auction));

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.updateAuction(auctionId, auctionRequest)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    // START AUCTION

    @Test
    void startAuction_shouldStartScheduledAuction() {

        auction.setStartTime(Instant.now().minusSeconds(60));
        auction.setEndTime(Instant.now().plusSeconds(3600));

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        when(auctionRepository.save(any(Auction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuctionResponse response =
                auctionService.startAuction(auctionId);

        assertEquals(AuctionStatus.ACTIVE, response.status());

        verify(auctionRepository).save(auction);
    }

    @Test
    void startAuction_shouldRejectStartingBeforeStartTime() {

        auction.setStartTime(Instant.now().plusSeconds(3600));

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.startAuction(auctionId)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void startAuction_shouldThrowExceptionWhenAuctionNotFound() {

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.empty());

        assertThrows(
                AuctionNotFoundException.class,
                () -> auctionService.startAuction(auctionId)
        );
    }

    // END AUCTION

    @Test
    void endAuction_shouldEndActiveAuctionWithoutChangingItemStatus() {

        auction.setStatus(AuctionStatus.ACTIVE);
        auction.setEndTime(Instant.now().minusSeconds(60));

        item.setStatus(ItemStatus.ASSIGNED_TO_AUCTION);

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        when(auctionRepository.save(any(Auction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuctionResponse response =
                auctionService.endAuction(auctionId);

        assertEquals(AuctionStatus.ENDED, response.status());

        // Item remains assigned until the sale/payment outcome is confirmed.
        assertEquals(ItemStatus.ASSIGNED_TO_AUCTION, item.getStatus());

        verify(auctionRepository).save(auction);
        verifyNoInteractions(itemRepository);
    }

    @Test
    void endAuction_shouldRejectEndingBeforeEndTime() {

        auction.setStatus(AuctionStatus.ACTIVE);
        auction.setEndTime(Instant.now().plusSeconds(3600));

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.endAuction(auctionId)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void endAuction_shouldRejectEndingNonActiveAuction() {

        auction.setStatus(AuctionStatus.SCHEDULED);

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.endAuction(auctionId)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    // CANCEL AUCTION

    @Test
    void cancelAuction_shouldCancelScheduledAuctionAndReleaseItem() {
        item.setStatus(ItemStatus.ASSIGNED_TO_AUCTION);

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        when(itemRepository.findByIdForUpdate(itemId))
                .thenReturn(Optional.of(item));

        when(auctionRepository.save(any(Auction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(itemRepository.save(any(Item.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        AuctionResponse response =
                auctionService.cancelAuction(auctionId);

        assertEquals(AuctionStatus.CANCELLED, response.status());
        assertEquals(ItemStatus.AVAILABLE, item.getStatus());

        verify(auctionRepository).save(auction);
        verify(itemRepository).save(item);
    }

    @Test
    void cancelAuction_shouldThrowExceptionWhenAuctionNotFound() {

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.empty());

        assertThrows(
                AuctionNotFoundException.class,
                () -> auctionService.cancelAuction(auctionId)
        );
    }

    @Test
    void cancelAuction_shouldThrowExceptionWhenItemNotFound() {

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        when(itemRepository.findByIdForUpdate(itemId))
                .thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> auctionService.cancelAuction(auctionId)
        );

        verify(auctionRepository, never()).save(any(Auction.class));
    }

    @Test
    void cancelAuction_shouldRejectCancellingEndedAuction() {

        auction.setStatus(AuctionStatus.ENDED);

        when(auctionRepository.findByIdForUpdate(auctionId))
                .thenReturn(Optional.of(auction));

        assertThrows(
                ItemOperationException.class,
                () -> auctionService.cancelAuction(auctionId)
        );

        verifyNoInteractions(itemRepository);
        verify(auctionRepository, never()).save(any(Auction.class));
    }
}
