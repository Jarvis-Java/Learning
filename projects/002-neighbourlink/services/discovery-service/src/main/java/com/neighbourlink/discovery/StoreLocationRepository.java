package com.neighbourlink.discovery;
import org.springframework.data.jpa.repository.*;
import org.springframework.data.repository.query.Param;
import java.util.*;
public interface StoreLocationRepository extends JpaRepository<StoreLocation,UUID> {
 @Query(value = """
   SELECT s.id, s.merchant_id, s.store_name, s.category, s.address, s.latitude, s.longitude,
          ST_Distance(s.location, ST_SetSRID(ST_MakePoint(:lon,:lat),4326)::geography) / 1000.0 AS distance_km
   FROM store_locations s
   WHERE s.discoverable = true
     AND ST_DWithin(s.location, ST_SetSRID(ST_MakePoint(:lon,:lat),4326)::geography, :radiusKm * 1000)
     AND (:category IS NULL OR lower(s.category) = lower(:category))
   ORDER BY s.location <-> ST_SetSRID(ST_MakePoint(:lon,:lat),4326)::geography
   LIMIT :limit
   """, nativeQuery=true)
 List<Object[]> nearby(@Param("lat") double lat,@Param("lon") double lon,@Param("radiusKm") double radiusKm,
                       @Param("category") String category,@Param("limit") int limit);
}
