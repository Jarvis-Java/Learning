package com.neighbourlink.fulfillment;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMax;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import org.springframework.http.HttpStatus;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;

import java.time.Instant;
import java.util.UUID;

@RestController
@RequestMapping("/api/v1/fulfillment")
public class FulfillmentController {

    private final JdbcTemplate jdbc;
    public FulfillmentController(JdbcTemplate jdbc) { this.jdbc = jdbc; }

    @PostMapping("/jobs")
    @ResponseStatus(HttpStatus.CREATED)
    @Transactional
    public Job create(@Valid @RequestBody CreateJob request) {
        UUID id = UUID.randomUUID();
        jdbc.update("""
            insert into delivery_job(id,order_id,merchant_id,status,drop_lat,drop_lon)
            values (?,?,?,'AWAITING_ASSIGNMENT',?,?)
            on conflict (order_id) do nothing
            """, id, request.orderId(), request.merchantId(), request.dropLatitude(), request.dropLongitude());
        ExistingJob result = jdbc.query("select id,order_id,merchant_id,status,drop_lat,drop_lon from delivery_job where order_id=?",
            (rs, n) -> new ExistingJob(new Job(rs.getObject("id", UUID.class), rs.getObject("order_id", UUID.class),
                rs.getObject("merchant_id", UUID.class), rs.getString("status")), rs.getObject("drop_lat", Double.class),
                rs.getObject("drop_lon", Double.class)), request.orderId()).stream().findFirst()
            .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Unable to create delivery job"));
        if (!result.job().merchantId().equals(request.merchantId())
            || !java.util.Objects.equals(result.latitude(), request.dropLatitude())
            || !java.util.Objects.equals(result.longitude(), request.dropLongitude()))
            throw new IllegalArgumentException("Order already has a delivery job with a different payload");
        return result.job();
    }

    @GetMapping("/jobs/available")
    public java.util.List<Job> available(@AuthenticationPrincipal Jwt jwt) {
        if (!hasRole(jwt, "DELIVERY_PARTNER")) throw new AccessDeniedException("Delivery partner role is required");
        return jdbc.query("select id,order_id,merchant_id,status from delivery_job where status='AWAITING_ASSIGNMENT' order by id limit 100",
            (rs, n) -> new Job(rs.getObject("id", UUID.class), rs.getObject("order_id", UUID.class),
                rs.getObject("merchant_id", UUID.class), rs.getString("status")));
    }

    @PostMapping("/jobs/{id}/accept")
    public Job accept(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        if (!hasRole(jwt, "DELIVERY_PARTNER")) throw new AccessDeniedException("Delivery partner role is required");
        UUID partnerId = subjectId(jwt);
        int changed = jdbc.update("""
            update delivery_job set delivery_partner_id=?,status='ASSIGNED',accepted_at=now(),version=version+1
            where id=? and status='AWAITING_ASSIGNMENT'
            """, partnerId, id);
        if (changed == 0) {
            Job existing = job(id);
            UUID assigned = jdbc.query("select delivery_partner_id from delivery_job where id=?", rs -> rs.next() ? rs.getObject(1, UUID.class) : null, id);
            if (partnerId.equals(assigned) && "ASSIGNED".equals(existing.status())) return existing;
            throw new IllegalStateException("Job not found or no longer available");
        }
        return get(id, jwt);
    }

    @PostMapping("/jobs/{id}/assign")
    public Job assign(@PathVariable UUID id, @Valid @RequestBody Assign request, @AuthenticationPrincipal Jwt jwt) {
        boolean operator = hasRole(jwt, "PLATFORM_ADMIN") || hasRole(jwt, "STORE_OPERATOR");
        if (!operator && (!hasRole(jwt, "DELIVERY_PARTNER") || !request.deliveryPartnerId().equals(subjectId(jwt))))
            throw new AccessDeniedException("A delivery partner may only assign a job to themselves");
        int changed = jdbc.update("""
            update delivery_job set delivery_partner_id=?,status='ASSIGNED',accepted_at=now(),version=version+1
            where id=? and status='AWAITING_ASSIGNMENT'
            """, request.deliveryPartnerId(), id);
        if (changed == 0) {
            Job existing = job(id);
            UUID assigned = jdbc.query("select delivery_partner_id from delivery_job where id=?", rs -> rs.next() ? rs.getObject(1, UUID.class) : null, id);
            if (request.deliveryPartnerId().equals(assigned) && "ASSIGNED".equals(existing.status())) return existing;
            throw new IllegalStateException("Job not found or no longer awaiting assignment");
        }
        return get(id, jwt);
    }

    @PostMapping("/jobs/{id}/status")
    public Job status(@PathVariable UUID id, @Valid @RequestBody StatusUpdate request, @AuthenticationPrincipal Jwt jwt) {
        requireAssignedOrOperator(id, jwt);
        String current = jdbc.query("select status from delivery_job where id=?", rs -> rs.next() ? rs.getString(1) : null, id);
        if (current == null) throw new jakarta.persistence.EntityNotFoundException("Delivery job not found: " + id);
        DeliveryLifecycle from;
        DeliveryLifecycle to;
        try {
            from = DeliveryLifecycle.valueOf(current);
            to = DeliveryLifecycle.valueOf(request.status());
        } catch (IllegalArgumentException invalid) {
            throw new IllegalArgumentException("Unknown delivery status: " + request.status(), invalid);
        }
        if (current.equals(request.status())) return get(id, jwt);
        if (!from.canTransitionTo(to)) {
            throw new IllegalStateException("Invalid delivery transition: " + current + " -> " + request.status());
        }
        int changed = jdbc.update("""
            update delivery_job set status=?,delivered_at=case when ?='DELIVERED' then now() else delivered_at end,
            version=version+1 where id=? and status=?
            """, request.status(), request.status(), id, current);
        if (changed == 0) throw new IllegalStateException("Delivery job changed concurrently; reload and retry");
        return get(id, jwt);
    }

    @PostMapping("/jobs/{id}/locations")
    @ResponseStatus(HttpStatus.ACCEPTED)
    public LocationEvent location(@PathVariable UUID id, @Valid @RequestBody LocationUpdate request, @AuthenticationPrincipal Jwt jwt) {
        requireAssignedPartnerOrAdmin(id, jwt);
        String status = jdbc.query("select status from delivery_job where id=?", rs -> rs.next() ? rs.getString(1) : null, id);
        if (status == null) throw new jakarta.persistence.EntityNotFoundException("Delivery job not found: " + id);
        if (!java.util.Set.of("ASSIGNED", "PICKED_UP", "OUT_FOR_DELIVERY").contains(status)) {
            throw new IllegalStateException("Location updates are not accepted in status " + status);
        }
        UUID eventId = UUID.randomUUID();
        Instant recordedAt = request.recordedAt() == null ? Instant.now() : request.recordedAt();
        jdbc.update("insert into delivery_location_event(id,job_id,latitude,longitude,accuracy_m,recorded_at) values(?,?,?,?,?,?)",
            eventId, id, request.latitude(), request.longitude(), request.accuracyMeters(), recordedAt);
        return new LocationEvent(eventId, id, request.latitude(), request.longitude(), recordedAt);
    }

    @GetMapping("/jobs/{id}")
    public Job get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt) {
        Job job = job(id);
        if (!hasRole(jwt, "PLATFORM_ADMIN") && !hasRole(jwt, "SUPPORT_AGENT") && !hasRole(jwt, "STORE_OPERATOR")) {
            UUID assigned = jdbc.query("select delivery_partner_id from delivery_job where id=?", rs -> rs.next() ? rs.getObject(1, UUID.class) : null, id);
            if (!subjectId(jwt).equals(assigned)) throw new AccessDeniedException("Delivery job belongs to another partner");
        }
        return job;
    }


    private Job job(UUID id) {
        return jdbc.query("select id,order_id,merchant_id,status from delivery_job where id=?",
            (rs, n) -> new Job(rs.getObject("id", UUID.class), rs.getObject("order_id", UUID.class),
                rs.getObject("merchant_id", UUID.class), rs.getString("status")), id).stream().findFirst()
            .orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Delivery job not found: " + id));
    }

    private void requireAssignedOrOperator(UUID id, Jwt jwt) {
        if (hasRole(jwt, "PLATFORM_ADMIN") || hasRole(jwt, "STORE_OPERATOR") || hasRole(jwt, "COMPENSATION_WORKER")) return;
        requireAssignedPartnerOrAdmin(id, jwt);
    }

    private void requireAssignedPartnerOrAdmin(UUID id, Jwt jwt) {
        if (hasRole(jwt, "PLATFORM_ADMIN")) return;
        UUID assigned = jdbc.query("select delivery_partner_id from delivery_job where id=?", rs -> rs.next() ? rs.getObject(1, UUID.class) : null, id);
        if (assigned == null || !assigned.equals(subjectId(jwt))) throw new AccessDeniedException("Delivery job is not assigned to this partner");
    }

    private static boolean hasRole(Jwt jwt, String role) {
        java.util.Map<String,Object> access = jwt.getClaim("realm_access");
        return access != null && access.get("roles") instanceof java.util.List<?> roles && roles.contains(role);
    }

    private static UUID subjectId(Jwt jwt) {
        try { return UUID.fromString(jwt.getSubject()); }
        catch (RuntimeException invalid) { throw new AccessDeniedException("Invalid delivery partner identity"); }
    }

    private record ExistingJob(Job job, Double latitude, Double longitude) {}
    public record CreateJob(@NotNull UUID orderId, @NotNull UUID merchantId,
        @NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double dropLatitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double dropLongitude) {}
    public record Assign(@NotNull UUID deliveryPartnerId) {}
    public record StatusUpdate(@NotBlank String status) {}
    public record LocationUpdate(@NotNull @DecimalMin("-90.0") @DecimalMax("90.0") Double latitude,
        @NotNull @DecimalMin("-180.0") @DecimalMax("180.0") Double longitude,
        @DecimalMin("0.0") Double accuracyMeters, Instant recordedAt) {}
    public record Job(UUID id, UUID orderId, UUID merchantId, String status) {}
    public record LocationEvent(UUID id, UUID jobId, Double latitude, Double longitude, Instant recordedAt) {}
}
