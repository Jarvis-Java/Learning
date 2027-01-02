package com.amit.projects.inventory.product;

import org.junit.jupiter.api.Test;
import java.math.BigDecimal;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class ProductServiceTest {
    private final ProductRepository repository = mock(ProductRepository.class);
    private final ProductService service = new ProductService(repository);
    @Test void rejectsDuplicateSku() {
        when(repository.existsBySku("SKU-1")).thenReturn(true);
        ProductRequest request = new ProductRequest("SKU-1", "Keyboard", new BigDecimal("25.00"), 4, 2);
        assertThrows(IllegalArgumentException.class, () -> service.create(request));
        verify(repository, never()).save(any());
    }
    @Test void stockCannotBecomeNegative() {
        Product product = new Product("SKU-2", "Mouse", new BigDecimal("10.00"), 2, 1);
        assertThrows(IllegalArgumentException.class, () -> product.adjustStock(-3));
        assertEquals(2, product.getQuantity());
    }
}
