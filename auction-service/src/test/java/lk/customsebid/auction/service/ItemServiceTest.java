package lk.customsebid.auction.service;

import lk.customsebid.auction.dto.ItemRequest;
import lk.customsebid.auction.dto.ItemResponse;
import lk.customsebid.auction.entity.Item;
import lk.customsebid.auction.enums.ItemStatus;
import lk.customsebid.auction.exception.ItemNotFoundException;
import lk.customsebid.auction.exception.ItemOperationException;
import lk.customsebid.auction.repository.ItemRepository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;

import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ItemServiceTest {

    @Mock
    private ItemRepository itemRepository;

    @InjectMocks
    private ItemService itemService;

    private UUID itemId;
    private Item testItem;
    private ItemRequest itemRequest;

    @BeforeEach
    void setUp() {

        itemId = UUID.randomUUID();

        testItem = new Item();
        testItem.setId(itemId);
        testItem.setTitle("Office Chair");
        testItem.setDescription("Ergonomic office chair");
        testItem.setCategory("Furniture");
        testItem.setCondition("Excellent");
        testItem.setStartingPrice(new BigDecimal("18000.00"));
        testItem.setStatus(ItemStatus.AVAILABLE);

        itemRequest = new ItemRequest();
        itemRequest.setTitle("Office Chair");
        itemRequest.setDescription("Ergonomic office chair");
        itemRequest.setCategory("Furniture");
        itemRequest.setCondition("Excellent");
        itemRequest.setStartingPrice(new BigDecimal("18000.00"));
    }

    @Test
    void createItem_shouldSaveAndReturnItem() {

        when(itemRepository.save(any(Item.class))).thenAnswer(invocation -> {
            Item savedItem = invocation.getArgument(0);
            savedItem.setId(itemId);
            return savedItem;
        });

        ItemResponse response = itemService.createItem(itemRequest);

        assertNotNull(response);
        assertEquals(itemId, response.getId());
        assertEquals("Office Chair", response.getTitle());
        assertEquals(ItemStatus.AVAILABLE, response.getStatus());

        verify(itemRepository, times(1)).save(any(Item.class));
    }

    @Test
    void getAllItems_shouldReturnAllItems() {

        when(itemRepository.findAll()).thenReturn(List.of(testItem));

        List<ItemResponse> response = itemService.getAllItems();

        assertEquals(1, response.size());
        assertEquals("Office Chair", response.get(0).getTitle());

        verify(itemRepository, times(1)).findAll();
    }

    @Test
    void getAllItems_shouldReturnEmptyListWhenNoItemsExist() {

        when(itemRepository.findAll()).thenReturn(List.of());

        List<ItemResponse> response = itemService.getAllItems();

        assertTrue(response.isEmpty());
    }

    @Test
    void getAllItems_shouldReturnItemsMatchingStatus() {

        when(itemRepository.findByStatus(ItemStatus.AVAILABLE))
                .thenReturn(List.of(testItem));

        List<ItemResponse> response =
                itemService.getAllItems(ItemStatus.AVAILABLE);

        assertEquals(1, response.size());
        assertEquals(ItemStatus.AVAILABLE, response.get(0).getStatus());

        verify(itemRepository).findByStatus(ItemStatus.AVAILABLE);
        verify(itemRepository, never()).findAll();
    }

    @Test
    void getAllItems_shouldReturnSoldItemsOnly() {

        testItem.setStatus(ItemStatus.SOLD);

        when(itemRepository.findByStatus(ItemStatus.SOLD))
                .thenReturn(List.of(testItem));

        List<ItemResponse> response =
                itemService.getAllItems(ItemStatus.SOLD);

        assertEquals(1, response.size());
        assertEquals(ItemStatus.SOLD, response.get(0).getStatus());

        verify(itemRepository).findByStatus(ItemStatus.SOLD);
    }

    @Test
    void getAllItems_shouldReturnAllStatusesWhenFilterIsNull() {

        when(itemRepository.findAll()).thenReturn(List.of(testItem));

        List<ItemResponse> response = itemService.getAllItems(null);

        assertEquals(1, response.size());

        verify(itemRepository).findAll();
        verify(itemRepository, never()).findByStatus(any());
    }

    @Test
    void getAllItems_shouldReturnEmptyListWhenNoItemsMatchStatus() {

        when(itemRepository.findByStatus(ItemStatus.INACTIVE))
                .thenReturn(List.of());

        List<ItemResponse> response =
                itemService.getAllItems(ItemStatus.INACTIVE);

        assertTrue(response.isEmpty());

        verify(itemRepository).findByStatus(ItemStatus.INACTIVE);
    }

    @Test
    void getItemById_shouldReturnItemWhenFound() {

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(testItem));

        ItemResponse response = itemService.getItemById(itemId);

        assertNotNull(response);
        assertEquals(itemId, response.getId());
        assertEquals("Office Chair", response.getTitle());
    }

    @Test
    void getItemById_shouldThrowExceptionWhenItemNotFound() {

        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> itemService.getItemById(itemId)
        );
    }

    @Test
    void updateItem_shouldUpdateAvailableItem() {

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(testItem));
        when(itemRepository.save(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));

        itemRequest.setTitle("Updated Office Chair");

        ItemResponse response = itemService.updateItem(itemId, itemRequest);

        assertEquals("Updated Office Chair", response.getTitle());
        assertEquals(ItemStatus.AVAILABLE, response.getStatus());

        verify(itemRepository).save(testItem);
    }

    @Test
    void updateItem_shouldThrowExceptionWhenItemNotFound() {

        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> itemService.updateItem(itemId, itemRequest)
        );

        verify(itemRepository, never()).save(any(Item.class));
    }

    @Test
    void updateItem_shouldThrowExceptionWhenItemIsNotAvailable() {

        testItem.setStatus(ItemStatus.INACTIVE);

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(testItem));

        assertThrows(
                ItemOperationException.class,
                () -> itemService.updateItem(itemId, itemRequest)
        );

        verify(itemRepository, never()).save(any(Item.class));
    }

    @Test
    void deleteItem_shouldDeactivateAvailableItem() {

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(testItem));
        when(itemRepository.save(any(Item.class))).thenAnswer(invocation -> invocation.getArgument(0));

        ItemResponse response = itemService.deleteItem(itemId);

        assertEquals(ItemStatus.INACTIVE, response.getStatus());

        verify(itemRepository).save(testItem);
    }

    @Test
    void deleteItem_shouldThrowExceptionWhenItemNotFound() {

        when(itemRepository.findById(itemId)).thenReturn(Optional.empty());

        assertThrows(
                ItemNotFoundException.class,
                () -> itemService.deleteItem(itemId)
        );

        verify(itemRepository, never()).save(any(Item.class));
    }

    @Test
    void deleteItem_shouldThrowExceptionWhenItemIsNotAvailable() {

        testItem.setStatus(ItemStatus.INACTIVE);

        when(itemRepository.findById(itemId)).thenReturn(Optional.of(testItem));

        assertThrows(
                ItemOperationException.class,
                () -> itemService.deleteItem(itemId)
        );

        verify(itemRepository, never()).save(any(Item.class));
    }
}
