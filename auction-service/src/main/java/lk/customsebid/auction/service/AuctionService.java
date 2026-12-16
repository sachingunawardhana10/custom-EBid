package lk.customsebid.auction.service;

import lk.customsebid.auction.dto.AuctionRequest;
import lk.customsebid.auction.dto.AuctionResponse;
import lk.customsebid.auction.entity.Auction;
import lk.customsebid.auction.entity.Item;
import lk.customsebid.auction.enums.AuctionStatus;
import lk.customsebid.auction.enums.ItemStatus;
import lk.customsebid.auction.exception.ItemNotFoundException;
import lk.customsebid.auction.exception.ItemOperationException;
import lk.customsebid.auction.exception.AuctionNotFoundException;
import lk.customsebid.auction.repository.AuctionRepository;
import lk.customsebid.auction.repository.ItemRepository;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

@Service
public class AuctionService {

    private final AuctionRepository auctionRepository;
    private final ItemRepository itemRepository;

    public AuctionService(AuctionRepository auctionRepository,
                          ItemRepository itemRepository) {
        this.auctionRepository = auctionRepository;
        this.itemRepository = itemRepository;
    }

    private AuctionResponse convertToResponse(Auction auction) {
        return new AuctionResponse(
                auction.getId(),
                auction.getItemId(),
                auction.getStartingPrice(),
                auction.getMinimumIncrement(),
                auction.getStartTime(),
                auction.getEndTime(),
                auction.getStatus(),
                auction.getCreatedBy(),
                auction.getCreatedAt(),
                auction.getUpdatedAt()
        );
    }

    // Create a new auction
    @Transactional
    public AuctionResponse createAuction(AuctionRequest request, UUID createdBy) {

        if (!request.endTime().isAfter(request.startTime())) {
            throw new ItemOperationException(
                    "Auction end time must be after start time"
            );
        }

        if (request.startTime().isBefore(Instant.now())) {
            throw new ItemOperationException(
                    "Auction start time cannot be in the past"
            );
        }

        Item item = itemRepository.findByIdForUpdate(request.itemId())
                .orElseThrow(() -> new ItemNotFoundException(
                        "Item not found with ID: " + request.itemId()
                ));

        if (item.getStatus() != ItemStatus.AVAILABLE) {
            throw new ItemOperationException(
                    "Only AVAILABLE items can be assigned to an auction. Current status: "
                            + item.getStatus()
            );
        }

        Auction auction = new Auction();
        auction.setItemId(item.getId());
        auction.setStartingPrice(request.startingPrice());
        auction.setMinimumIncrement(request.minimumIncrement());
        auction.setStartTime(request.startTime());
        auction.setEndTime(request.endTime());
        auction.setStatus(AuctionStatus.SCHEDULED);
        auction.setCreatedBy(createdBy);

        Auction savedAuction = auctionRepository.save(auction);

        item.setStatus(ItemStatus.ASSIGNED_TO_AUCTION);
        itemRepository.save(item);

        return convertToResponse(savedAuction);
    }

    // Retrieve all auctions
    public List<AuctionResponse> getAllAuctions() {
        return auctionRepository.findAll()
                .stream()
                .map(this::convertToResponse)
                .toList();
    }

    // Retrieve an auction by ID
    public AuctionResponse getAuctionById(UUID id) {
        Auction auction = auctionRepository.findById(id)
                .orElseThrow(() -> new AuctionNotFoundException(
                        "Auction not found with ID: " + id
                ));

        return convertToResponse(auction);
    }

    // Update an existing auction
    @Transactional
    public AuctionResponse updateAuction(UUID id, AuctionRequest request) {

        Auction auction = auctionRepository.findById(id)
                .orElseThrow(() -> new AuctionNotFoundException(
                        "Auction not found with ID: " + id
                ));

        if (auction.getStatus() != AuctionStatus.DRAFT
                && auction.getStatus() != AuctionStatus.SCHEDULED) {
            throw new ItemOperationException(
                    "Only DRAFT or SCHEDULED auctions can be updated"
            );
        }

        if (!request.endTime().isAfter(request.startTime())) {
            throw new ItemOperationException(
                    "Auction end time must be after start time"
            );
        }

        if (request.startTime().isBefore(Instant.now())) {
            throw new ItemOperationException(
                    "Auction start time cannot be in the past"
            );
        }

        if (!auction.getItemId().equals(request.itemId())) {
            throw new ItemOperationException(
                    "An auction's assigned item cannot be changed"
            );
        }

        auction.setStartingPrice(request.startingPrice());
        auction.setMinimumIncrement(request.minimumIncrement());
        auction.setStartTime(request.startTime());
        auction.setEndTime(request.endTime());

        Auction updatedAuction = auctionRepository.save(auction);

        return convertToResponse(updatedAuction);
    }

    // Start a scheduled auction
    @Transactional
    public AuctionResponse startAuction(UUID id) {

        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AuctionNotFoundException(
                        "Auction not found with ID: " + id
                ));

        Instant now = Instant.now();

        if (auction.getStatus() != AuctionStatus.SCHEDULED) {
            throw new ItemOperationException(
                    "Only SCHEDULED auctions can be started"
            );
        }

        if (now.isBefore(auction.getStartTime())) {
            throw new ItemOperationException(
                    "Auction cannot start before its scheduled start time"
            );
        }

        if (!now.isBefore(auction.getEndTime())) {
            throw new ItemOperationException(
                    "Auction has already passed its scheduled end time"
            );
        }

        auction.setStatus(AuctionStatus.ACTIVE);

        Auction savedAuction = auctionRepository.save(auction);

        return convertToResponse(savedAuction);
    }

    // End an active auction
    @Transactional
    public AuctionResponse endAuction(UUID id) {

        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AuctionNotFoundException(
                        "Auction not found with ID: " + id
                ));

        if (auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new ItemOperationException(
                    "Only ACTIVE auctions can be ended"
            );
        }

        if (Instant.now().isBefore(auction.getEndTime())) {
            throw new ItemOperationException(
                    "Auction cannot end before its scheduled end time"
            );
        }

        auction.setStatus(AuctionStatus.ENDED);

        Auction savedAuction = auctionRepository.save(auction);

        return convertToResponse(savedAuction);
    }

    // Cancel an auction
    @Transactional
    public AuctionResponse cancelAuction(UUID id) {

        Auction auction = auctionRepository.findByIdForUpdate(id)
                .orElseThrow(() -> new AuctionNotFoundException(
                        "Auction not found with ID: " + id
                ));

        if (auction.getStatus() != AuctionStatus.DRAFT
                && auction.getStatus() != AuctionStatus.SCHEDULED
                && auction.getStatus() != AuctionStatus.ACTIVE) {
            throw new ItemOperationException(
                    "Only DRAFT, SCHEDULED or ACTIVE auctions can be cancelled"
            );
        }

        Item item = itemRepository.findByIdForUpdate(auction.getItemId())
                .orElseThrow(() -> new ItemNotFoundException(
                        "Item not found with ID: " + auction.getItemId()
                ));

        if (item.getStatus() == ItemStatus.ASSIGNED_TO_AUCTION) {
            item.setStatus(ItemStatus.AVAILABLE);
            itemRepository.save(item);
        } else if (item.getStatus() != ItemStatus.AVAILABLE) {
            throw new ItemOperationException(
                    "The auction item cannot be released. Current item status: "
                            + item.getStatus()
            );
        }

        auction.setStatus(AuctionStatus.CANCELLED);

        Auction savedAuction = auctionRepository.save(auction);

        return convertToResponse(savedAuction);
    }
}
