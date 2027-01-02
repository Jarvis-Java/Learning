package com.amit.projects.inventory.product;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import java.util.List;

@Service
@Transactional
public class ProductService {
    private final ProductRepository repository;
    public ProductService(ProductRepository repository) { this.repository = repository; }
    public ProductResponse create(ProductRequest request) {
        if (repository.existsBySku(request.sku())) throw new IllegalArgumentException("SKU already exists: " + request.sku());
        return ProductResponse.from(repository.save(new Product(request.sku(), request.name(), request.price(), request.quantity(), request.reorderLevel())));
    }
    @Transactional(readOnly=true) public List<ProductResponse> findAll() { return repository.findAll().stream().map(ProductResponse::from).toList(); }
    @Transactional(readOnly=true) public ProductResponse findById(Long id) { return ProductResponse.from(get(id)); }
    public ProductResponse update(Long id, ProductRequest request) {
        Product p = get(id);
        if (!p.getSku().equals(request.sku()) && repository.existsBySku(request.sku())) throw new IllegalArgumentException("SKU already exists: " + request.sku());
        p.update(request.name(), request.price(), request.reorderLevel());
        p.adjustStock(request.quantity() - p.getQuantity());
        return ProductResponse.from(p);
    }
    public ProductResponse adjustStock(Long id, int delta) { Product p=get(id); p.adjustStock(delta); return ProductResponse.from(p); }
    @Transactional(readOnly=true) public List<ProductResponse> lowStock() { return repository.findByQuantityLessThanEqual(10).stream().map(ProductResponse::from).toList(); }
    public void delete(Long id) { repository.delete(get(id)); }
    private Product get(Long id) { return repository.findById(id).orElseThrow(() -> new ProductNotFoundException(id)); }
}
