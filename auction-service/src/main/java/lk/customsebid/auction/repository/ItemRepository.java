package lk.customsebid.auction.repository;

import lk.customsebid.auction.entity.Item;
import lk.customsebid.auction.enums.ItemStatus;

import jakarta.persistence.LockModeType;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

public interface ItemRepository extends JpaRepository<Item, UUID> {

    // Retrieve items by status
    List<Item> findByStatus(ItemStatus status);

    // Retrieve an item with a database-level write lock
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("SELECT i FROM Item i WHERE i.id = :id")
    Optional<Item> findByIdForUpdate(@Param("id") UUID id);

}
