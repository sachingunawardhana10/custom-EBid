package lk.customsebid.auction.controller;

import lk.customsebid.auction.dto.ItemRequest;
import lk.customsebid.auction.dto.ItemResponse;
import lk.customsebid.auction.enums.ItemStatus;
import lk.customsebid.auction.service.ItemService;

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

@WebMvcTest(ItemController.class)
class ItemControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockitoBean
    private ItemService itemService;

    private final UUID itemId =
            UUID.fromString("11111111-1111-1111-1111-111111111111");

    private ItemResponse createItemResponse(ItemStatus status) {
        Instant now = Instant.parse("2026-12-25T10:00:00Z");

        return new ItemResponse(
                itemId,
                "Test Laptop",
                "Laptop for testing",
                "Electronics",
                "Good",
                new BigDecimal("50000.00"),
                status,
                now,
                now
        );
    }

    @Test
    void getAllItems_shouldReturnAllItems() throws Exception {

        when(itemService.getAllItems(null))
                .thenReturn(List.of(
                        createItemResponse(ItemStatus.AVAILABLE),
                        createItemResponse(ItemStatus.SOLD)
                ));

        mockMvc.perform(get("/api/items"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        verify(itemService).getAllItems(null);
    }

    @Test
    void getAllItems_shouldFilterByAvailableStatus() throws Exception {

        when(itemService.getAllItems(ItemStatus.AVAILABLE))
                .thenReturn(List.of(
                        createItemResponse(ItemStatus.AVAILABLE)
                ));

        mockMvc.perform(get("/api/items")
                        .param("status", "AVAILABLE"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("AVAILABLE"));

        verify(itemService).getAllItems(ItemStatus.AVAILABLE);
    }

    @Test
    void getAllItems_shouldFilterBySoldStatus() throws Exception {

        when(itemService.getAllItems(ItemStatus.SOLD))
                .thenReturn(List.of(
                        createItemResponse(ItemStatus.SOLD)
                ));

        mockMvc.perform(get("/api/items")
                        .param("status", "SOLD"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].status").value("SOLD"));

        verify(itemService).getAllItems(ItemStatus.SOLD);
    }

    @Test
    void getAllItems_shouldReturnBadRequestForInvalidStatus() throws Exception {

        mockMvc.perform(get("/api/items")
                        .param("status", "PENDING"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void getItemById_shouldReturnItem() throws Exception {

        when(itemService.getItemById(itemId))
                .thenReturn(createItemResponse(ItemStatus.AVAILABLE));

        mockMvc.perform(get("/api/items/{id}", itemId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(itemId.toString()))
                .andExpect(jsonPath("$.title").value("Test Laptop"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void createItem_shouldReturnCreatedItem() throws Exception {

        ItemRequest request = new ItemRequest();
        request.setTitle("Test Laptop");
        request.setDescription("Laptop for testing");
        request.setCategory("Electronics");
        request.setCondition("Good");
        request.setStartingPrice(new BigDecimal("50000.00"));

        when(itemService.createItem(any(ItemRequest.class)))
                .thenReturn(createItemResponse(ItemStatus.AVAILABLE));

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.title").value("Test Laptop"))
                .andExpect(jsonPath("$.status").value("AVAILABLE"));
    }

    @Test
    void createItem_shouldReturnBadRequestForInvalidRequest() throws Exception {

        ItemRequest request = new ItemRequest();
        request.setTitle("");
        request.setStartingPrice(new BigDecimal("0"));

        mockMvc.perform(post("/api/items")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(request)))
                .andExpect(status().isBadRequest());
    }
}
