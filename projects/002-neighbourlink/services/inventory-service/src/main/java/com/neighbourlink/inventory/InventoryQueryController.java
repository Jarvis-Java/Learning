package com.neighbourlink.inventory;
import org.springframework.jdbc.core.JdbcTemplate;import org.springframework.web.bind.annotation.*;import java.util.*;
@RestController @RequestMapping("/api/v1/inventory") public class InventoryQueryController{private final JdbcTemplate jdbc;public InventoryQueryController(JdbcTemplate j){jdbc=j;}
@GetMapping("/stores/{storeId}/skus/{sku}") public Stock stock(@PathVariable UUID storeId,@PathVariable String sku){return jdbc.queryForObject("select store_id,sku,on_hand,reserved,on_hand-reserved as available from inventory_balance where store_id=? and sku=?",(rs,n)->new Stock(rs.getObject("store_id",UUID.class),rs.getString("sku"),rs.getLong("on_hand"),rs.getLong("reserved"),rs.getLong("available")),storeId,sku);}
public record Stock(UUID storeId,String sku,long onHand,long reserved,long available){} }
