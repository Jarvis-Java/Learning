package com.neighbourlink.inventory;

import jakarta.persistence.EntityNotFoundException;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Service;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
public class InventoryCommandService {
    private final InventoryBalanceRepository balances;
    private final JdbcTemplate jdbc;

    public InventoryCommandService(InventoryBalanceRepository balances, JdbcTemplate jdbc) {
        this.balances = balances;
        this.jdbc = jdbc;
    }

    @Transactional
    public InventoryBalance reserve(UUID storeId, String sku, long quantity, UUID orderId) {
        if (quantity <= 0) throw new IllegalArgumentException("Reservation quantity must be positive");
        // Serialize reservations for a store/SKU before checking the reservation idempotency record.
        InventoryBalance balance = balances.findByStoreIdAndSkuForUpdate(storeId, sku)
            .orElseThrow(() -> new EntityNotFoundException("SKU not stocked by this store"));
        var existing = jdbc.query("select status,quantity from stock_reservation where order_id=? and store_id=? and sku=?",
            (rs, n) -> new Reservation(rs.getLong("quantity"), rs.getString("status")), orderId, storeId, sku);
        if (!existing.isEmpty()) {
            Reservation prior = existing.get(0);
            if (prior.quantity() != quantity) throw new IllegalArgumentException("Idempotency conflict: reservation quantity differs");
            if ("RESERVED".equals(prior.status())) return balance;
            throw new IllegalStateException("Reservation for this order was already released");
        }

        balance.reserve(quantity);
        balances.save(balance);
        jdbc.update("""
            insert into stock_reservation(id,order_id,store_id,sku,quantity,status,expires_at)
            values(?,?,?,?,?,'RESERVED',now()+interval '15 minutes')
            """, UUID.randomUUID(), orderId, storeId, sku, quantity);
        return balance;
    }

    @Transactional
    public InventoryBalance release(UUID storeId, String sku, long quantity, UUID orderId) {
        if (quantity <= 0) throw new IllegalArgumentException("Release quantity must be positive");
        InventoryBalance balance = balances.findByStoreIdAndSkuForUpdate(storeId, sku)
            .orElseThrow(() -> new EntityNotFoundException("SKU not stocked by this store"));
        var rows = jdbc.query("""
            select id,quantity,status from stock_reservation
            where order_id=? and store_id=? and sku=? for update
            """, (rs, n) -> new ReservationRow(rs.getObject("id", UUID.class), rs.getLong("quantity"), rs.getString("status"), storeId, sku),
            orderId, storeId, sku);
        if (rows.isEmpty()) throw new EntityNotFoundException("Active reservation not found");
        ReservationRow reservation = rows.get(0);
        if (!"RESERVED".equals(reservation.status())) throw new IllegalStateException("Reservation is not active");
        if (reservation.quantity() != quantity) throw new IllegalArgumentException("Release quantity does not match reservation");

        balance.release(quantity);
        balances.save(balance);
        jdbc.update("update stock_reservation set status='RELEASED' where id=? and status='RESERVED'", reservation.id());
        return balance;
    }


    @Transactional
    public InventoryBalance adjust(UUID storeId, String sku, long delta, String idempotencyKey, UUID actorId) {
        if (delta == 0) throw new IllegalArgumentException("Stock adjustment cannot be zero");
        if (idempotencyKey == null || idempotencyKey.isBlank() || idempotencyKey.length() > 150)
            throw new IllegalArgumentException("A valid Idempotency-Key header is required");
        InventoryBalance balance = balances.findByStoreIdAndSkuForUpdate(storeId, sku)
            .orElseThrow(() -> new EntityNotFoundException("SKU not stocked by this store"));
        var existing = jdbc.query("select store_id,sku,quantity,movement_type,actor_id from stock_ledger where idempotency_key=?",
            (rs, n) -> new LedgerEntry(rs.getObject("store_id", UUID.class), rs.getString("sku"),
                rs.getLong("quantity"), rs.getString("movement_type"), rs.getObject("actor_id", UUID.class)), idempotencyKey);
        if (!existing.isEmpty()) {
            LedgerEntry prior = existing.get(0);
            String movement = delta > 0 ? "STOCK_IN" : "STOCK_OUT";
            if (!prior.storeId().equals(storeId) || !prior.sku().equals(sku)
                || prior.quantity() != Math.abs(delta) || !prior.movementType().equals(movement)
                || !prior.actorId().equals(actorId)) {
                throw new IllegalArgumentException("Idempotency-Key was already used with a different stock adjustment");
            }
            return balance;
        }
        balance.adjustOnHand(delta);
        balances.save(balance);
        jdbc.update("""
            insert into stock_ledger(id,store_id,sku,movement_type,quantity,reference_id,idempotency_key,actor_id)
            values(?,?,?,?,?,null,?,?)
            """, UUID.randomUUID(), storeId, sku, delta > 0 ? "STOCK_IN" : "STOCK_OUT",
            Math.abs(delta), idempotencyKey, actorId);
        return balance;
    }

    @Scheduled(fixedDelayString = "${app.inventory.expiry-delay-ms:30000}")
    @Transactional
    public void expireReservations() {
        var expired = jdbc.query("""
            select id,store_id,sku,quantity from stock_reservation
            where status='RESERVED' and expires_at <= now()
            order by expires_at limit 100
            """, (rs, n) -> new ReservationCandidate(rs.getObject("id", UUID.class), rs.getLong("quantity"),
                rs.getObject("store_id", UUID.class), rs.getString("sku")));
        for (ReservationCandidate row : expired) {
            // Lock order is always balance first, then reservation, matching reserve/release and avoiding deadlocks.
            InventoryBalance balance = balances.findByStoreIdAndSkuForUpdate(row.storeId(), row.sku())
                .orElseThrow(() -> new EntityNotFoundException("Inventory balance missing for expired reservation"));
            var current = jdbc.query("select quantity,status from stock_reservation where id=? for update",
                (rs, n) -> new Reservation(rs.getLong("quantity"), rs.getString("status")), row.id());
            if (current.isEmpty() || !"RESERVED".equals(current.get(0).status())) continue;
            balance.release(current.get(0).quantity());
            balances.save(balance);
            jdbc.update("update stock_reservation set status='EXPIRED' where id=? and status='RESERVED'", row.id());
        }
    }

    private record LedgerEntry(UUID storeId, String sku, long quantity, String movementType, UUID actorId) {}

    private record Reservation(long quantity, String status) {}
    private record ReservationRow(UUID id, long quantity, String status, UUID storeId, String sku) {}
    private record ReservationCandidate(UUID id, long quantity, UUID storeId, String sku) {}
}
