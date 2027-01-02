package com.neighbourlink.orders;
import jakarta.persistence.EntityNotFoundException; import org.springframework.web.bind.annotation.*; import org.springframework.security.access.AccessDeniedException; import org.springframework.security.core.annotation.AuthenticationPrincipal; import org.springframework.security.oauth2.jwt.Jwt; import java.util.*;
@RestController @RequestMapping("/api/v1/orders") public class OrderQueryController { private final OrderRepository orders; private final OrderLineRepository lines; public OrderQueryController(OrderRepository o,OrderLineRepository l){orders=o;lines=l;}
 @GetMapping("/{id}") public Detail get(@PathVariable UUID id, @AuthenticationPrincipal Jwt jwt){
 CustomerOrder o=orders.findById(id).orElseThrow(()->new EntityNotFoundException("Order not found"));
 Map<String,Object> realmAccess=jwt.getClaim("realm_access");
 boolean privileged=realmAccess!=null && realmAccess.get("roles") instanceof List<?> roles && (roles.contains("PLATFORM_ADMIN")||roles.contains("SUPPORT_AGENT"));
 if(!privileged && !o.getCustomerId().toString().equals(jwt.getSubject())) throw new AccessDeniedException("Order belongs to another customer");
 return new Detail(OrderApi.OrderResponse.from(o),lines.findAllByOrderId(id).stream().map(x->new Line(x.getSku(),x.getProductName(),x.getQuantity(),x.getUnitPrice())).toList());}
 public record Line(String sku,String productName,int quantity,java.math.BigDecimal unitPrice){} public record Detail(OrderApi.OrderResponse order,List<Line> lines){}
}
