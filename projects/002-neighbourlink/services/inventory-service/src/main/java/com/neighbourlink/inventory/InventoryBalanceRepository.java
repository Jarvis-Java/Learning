package com.neighbourlink.inventory;

import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.Optional;
import java.util.UUID;

public interface InventoryBalanceRepository extends JpaRepository<InventoryBalance, UUID> {
    Optional<InventoryBalance> findByStoreIdAndSku(UUID storeId, String sku);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select balance from InventoryBalance balance where balance.storeId = :storeId and balance.sku = :sku")
    Optional<InventoryBalance> findByStoreIdAndSkuForUpdate(@Param("storeId") UUID storeId, @Param("sku") String sku);
}
