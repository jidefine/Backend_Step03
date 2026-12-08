package com.ecommerce.product.service;

import com.ecommerce.product.dto.CreateProductRequest;
import com.ecommerce.product.exception.NotFoundException;
import com.ecommerce.product.exception.StockReserveException;
import com.ecommerce.product.model.Product;
import com.ecommerce.product.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional
    public Product createProduct(CreateProductRequest request) {
        Product product = new Product();
        product.setName(request.name());
        product.setPrice(request.price());
        product.setStock(request.stock());
        return productRepository.save(product);
    }

    public Product getProductById(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Product not found: " + id));
    }

    /** Saga 3단계 (T3): 재고를 차감(예약)한다. */
    @Transactional
    public void reserveStock(Long productId, Integer quantity) {
        if (quantity == null || quantity <= 0) {
            throw new StockReserveException("Invalid quantity: " + quantity);
        }

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new StockReserveException("Product not found: " + productId));
        int currentStock = product.getStock() == null ? 0 : product.getStock();

        if (currentStock < quantity) {
            throw new StockReserveException("Not enough stock: productId=" + productId
                    + ", stock=" + currentStock + ", requested=" + quantity);
        }

        product.setStock(currentStock - quantity);
    }
}
