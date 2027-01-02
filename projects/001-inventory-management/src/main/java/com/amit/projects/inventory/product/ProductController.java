package com.amit.projects.inventory.product;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/products")
public class ProductController {
    private final ProductService service;
    public ProductController(ProductService service) { this.service=service; }
    @PostMapping @ResponseStatus(HttpStatus.CREATED) public ProductResponse create(@Valid @RequestBody ProductRequest request) { return service.create(request); }
    @GetMapping public List<ProductResponse> all() { return service.findAll(); }
    @GetMapping("/low-stock") public List<ProductResponse> lowStock() { return service.lowStock(); }
    @GetMapping("/{id}") public ProductResponse get(@PathVariable Long id) { return service.findById(id); }
    @PutMapping("/{id}") public ProductResponse update(@PathVariable Long id, @Valid @RequestBody ProductRequest request) { return service.update(id, request); }
    @PatchMapping("/{id}/stock") public ProductResponse adjust(@PathVariable Long id, @RequestBody Map<String,Integer> body) { return service.adjustStock(id, body.getOrDefault("delta",0)); }
    @DeleteMapping("/{id}") @ResponseStatus(HttpStatus.NO_CONTENT) public void delete(@PathVariable Long id) { service.delete(id); }
}
