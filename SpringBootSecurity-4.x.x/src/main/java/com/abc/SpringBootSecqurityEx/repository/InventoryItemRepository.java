package com.abc.SpringBootSecqurityEx.repository;

import com.abc.SpringBootSecqurityEx.entity.InventoryItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Repository;
import org.springframework.data.jpa.repository.Lock;
import jakarta.persistence.LockModeType;

import java.util.List;
import java.util.Optional;

@Repository
public interface InventoryItemRepository extends JpaRepository<InventoryItem, Long> {
    @Override
    List<InventoryItem> findAll(Sort sort);
    List<InventoryItem> findByPart_Id(Long partId);
    boolean existsByPart_Id(Long partId);
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<InventoryItem> findByPart_IdAndWarehouseAndLotNumber(Long partId, String warehouse, String lotNumber);
}
