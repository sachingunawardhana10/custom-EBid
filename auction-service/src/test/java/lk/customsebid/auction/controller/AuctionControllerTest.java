package lk.customsebid.auction.controller;

import lk.customsebid.auction.dto.AuctionRequest;
import lk.customsebid.auction.dto.AuctionResponse;
import lk.customsebid.auction.enums.AuctionStatus;
import lk.customsebid.auction.service.AuctionService;

import org.junit.jupiter.api.Test;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

import tools.jackson.databind.ObjectMapper;

@WebMvcTest(AuctionController.class)
class AuctionControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private AuctionService auctionService;

    private final UUID auctionId =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    private final UUID itemId =
            UUID.fromString("22222222-2222-2222-2222-222222222222");

    private final UUID createdBy =
            UUID.fromString("00000000-0000-0000-0000-000000000001");

    private AuctionResponse createAuctionResponse(AuctionStatus status) {

        Instant now = Instant.parse("2026-12-30T10:00:00Z");

        return new AuctionResponse(
                auctionId,
                itemId,
                new BigDecimal("50000.00"),
                new BigDecimal("1000.00"),
                now.plusSeconds(3600),
                now.plusSeconds(7200),
                status,
                createdBy,
                now,
                now
        );
    }

    private AuctionRequest createAuctionRequest() {

        Instant now = Instant.now();

        return new AuctionRequest(
                itemId,
                new BigDecimal("50000.00"),
                new BigDecimal("1000.00"),
                now.plusSeconds(3600),
                now.plusSeconds(7200)
        );
    }

    @Test
    void getAllAuctions_shouldReturnAllAuctions() throws Exception {

        when(auctionService.getAllAuctions())
                .thenReturn(List.of(
                        createAuctionResponse(AuctionStatus.SCHEDULED),
                        createAuctionResponse(AuctionStatus.ENDED)
                ));

        mockMvc.perform(get("/api/auctions"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(auctionService).getAllAuctions();
    }

    @Test
    void getAuctionById_shouldReturnAuction() throws Exception {

        when(auctionService.getAuctionById(auctionId))
                .thenReturn(createAuctionResponse(AuctionStatus.SCHEDULED));

        mockMvc.perform(get("/api/auctions/{id}", auctionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(auctionId.toString()))
                .andExpect(jsonPath("$.itemId").value(itemId.toString()))
                .andExpect(jsonPath("$.startingPrice").value(50000.00))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    void createAuction_shouldReturnCreatedAuction() throws Exception {

        AuctionRequest request = createAuctionRequest();

        when(auctionService.createAuction(
                any(AuctionRequest.class), eq(createdBy)))
                .thenReturn(createAuctionResponse(AuctionStatus.SCHEDULED));

        mockMvc.perform(post("/api/auctions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.itemId").value(itemId.toString()))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    void createAuction_shouldReturnBadRequestForInvalidRequest() throws Exception {

        AuctionRequest request = new AuctionRequest(
                null,
                new BigDecimal("0"),
                new BigDecimal("1000.00"),
                Instant.now().plusSeconds(3600),
                Instant.now().plusSeconds(7200)
        );

        mockMvc.perform(post("/api/auctions")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void updateAuction_shouldReturnUpdatedAuction() throws Exception {

        AuctionRequest request = createAuctionRequest();

        when(auctionService.updateAuction(
                eq(auctionId), any(AuctionRequest.class)))
                .thenReturn(createAuctionResponse(AuctionStatus.SCHEDULED));

        mockMvc.perform(put("/api/auctions/{id}", auctionId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(auctionId.toString()))
                .andExpect(jsonPath("$.status").value("SCHEDULED"));
    }

    @Test
    void startAuction_shouldReturnActiveAuction() throws Exception {

        when(auctionService.startAuction(auctionId))
                .thenReturn(createAuctionResponse(AuctionStatus.ACTIVE));

        mockMvc.perform(post("/api/auctions/{id}/start", auctionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ACTIVE"));
    }

    @Test
    void endAuction_shouldReturnEndedAuction() throws Exception {

        when(auctionService.endAuction(auctionId))
                .thenReturn(createAuctionResponse(AuctionStatus.ENDED));

        mockMvc.perform(post("/api/auctions/{id}/end", auctionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("ENDED"));
    }

    @Test
    void cancelAuction_shouldReturnCancelledAuction() throws Exception {

        when(auctionService.cancelAuction(auctionId))
                .thenReturn(createAuctionResponse(AuctionStatus.CANCELLED));

        mockMvc.perform(post("/api/auctions/{id}/cancel", auctionId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("CANCELLED"));
    }
}
