package com.neighbourlink.discovery;
import jakarta.persistence.*;
import java.util.UUID;
@Entity @Table(name="store_locations")
public class StoreLocation {
 @Id private UUID id;
 @Column(nullable=false) private UUID merchantId;
 @Column(nullable=false) private String storeName;
 @Column(nullable=false) private String category;
 @Column(nullable=false) private String address;
 @Column(nullable=false) private double latitude;
 @Column(nullable=false) private double longitude;
 @Column(nullable=false) private boolean discoverable=true;
 protected StoreLocation(){}
 public UUID getId(){return id;} public UUID getMerchantId(){return merchantId;} public String getStoreName(){return storeName;}
 public String getCategory(){return category;} public String getAddress(){return address;}
 public double getLatitude(){return latitude;} public double getLongitude(){return longitude;}
}
