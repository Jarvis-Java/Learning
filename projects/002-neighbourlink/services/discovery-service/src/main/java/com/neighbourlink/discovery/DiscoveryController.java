package com.neighbourlink.discovery;
import org.springframework.web.bind.annotation.*;
import jakarta.validation.constraints.*;
import java.util.*;
@RestController @RequestMapping("/api/v1/discovery")
public class DiscoveryController {
 private final StoreLocationRepository repository;
 public DiscoveryController(StoreLocationRepository repository){this.repository=repository;}
 @GetMapping("/stores")
 public List<Map<String,Object>> nearby(@RequestParam @DecimalMin("-90") @DecimalMax("90") double lat,
   @RequestParam @DecimalMin("-180") @DecimalMax("180") double lon,
   @RequestParam(defaultValue="5") @DecimalMin("0.1") @DecimalMax("50") double radiusKm,
   @RequestParam(required=false) String category,@RequestParam(defaultValue="30") @Min(1) @Max(100) int limit) {
   return repository.nearby(lat,lon,radiusKm,category,limit).stream().map(row -> {
     var result=new LinkedHashMap<String,Object>();
     result.put("id",row[0]); result.put("merchantId",row[1]); result.put("name",row[2]);
     result.put("category",row[3]); result.put("address",row[4]); result.put("latitude",row[5]);
     result.put("longitude",row[6]); result.put("distanceKm",row[7]); return result;
   }).toList();
 }

 @GetMapping("/stores/{storeId}")
 public StoreDetail getStore(@PathVariable UUID storeId) {
   StoreLocation store = repository.findById(storeId).orElseThrow(() -> new jakarta.persistence.EntityNotFoundException("Store not found"));
   return new StoreDetail(store.getId(), store.getMerchantId(), store.getStoreName(), store.getCategory(), store.getAddress(), store.getLatitude(), store.getLongitude());
 }
 public record StoreDetail(UUID id, UUID merchantId, String name, String category, String address, double latitude, double longitude) {}
}
