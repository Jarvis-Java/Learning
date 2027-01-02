package com.neighbourlink.inventory;

import org.junit.jupiter.api.Test;
import java.lang.reflect.Field;
import java.util.UUID;
import static org.junit.jupiter.api.Assertions.*;

class InventoryBalanceTest {
    private InventoryBalance balance(long onHand, long reserved) throws Exception {
        var balance = new InventoryBalance();
        set(balance, "id", UUID.randomUUID());
        set(balance, "merchantId", UUID.randomUUID());
        set(balance, "storeId", UUID.randomUUID());
        set(balance, "sku", "RICE-5KG");
        set(balance, "onHand", onHand);
        set(balance, "reserved", reserved);
        return balance;
    }

    private static void set(Object target, String fieldName, Object value) throws Exception {
        Field field = target.getClass().getDeclaredField(fieldName);
        field.setAccessible(true);
        field.set(target, value);
    }

    @Test void reserveReducesAvailableStock() throws Exception {
        var balance = balance(10, 2);
        balance.reserve(3);
        assertEquals(5, balance.getAvailable());
        assertEquals(5, balance.getReserved());
    }

    @Test void reserveRejectsInsufficientStock() throws Exception {
        var balance = balance(10, 8);
        assertThrows(InsufficientStockException.class, () -> balance.reserve(3));
        assertEquals(2, balance.getAvailable());
    }

    @Test void releaseRestoresAvailableStock() throws Exception {
        var balance = balance(10, 4);
        balance.release(3);
        assertEquals(9, balance.getAvailable());
        assertEquals(1, balance.getReserved());
    }

    @Test void releaseRejectsMoreThanReserved() throws Exception {
        var balance = balance(10, 1);
        assertThrows(IllegalArgumentException.class, () -> balance.release(2));
    }

    @Test void adjustmentCannotReduceOnHandBelowReservations() throws Exception {
        var balance = balance(10, 4);
        assertThrows(IllegalArgumentException.class, () -> balance.adjustOnHand(-7));
        assertEquals(10, balance.getOnHand());
    }

    @Test void positiveAdjustmentIncreasesOnHand() throws Exception {
        var balance = balance(10, 4);
        balance.adjustOnHand(5);
        assertEquals(15, balance.getOnHand());
        assertEquals(11, balance.getAvailable());
    }

    @Test void adjustmentOverflowIsRejected() throws Exception {
        var balance = balance(Long.MAX_VALUE, 0);
        assertThrows(IllegalArgumentException.class, () -> balance.adjustOnHand(1));
        assertEquals(Long.MAX_VALUE, balance.getOnHand());
    }
}
