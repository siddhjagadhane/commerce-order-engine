package com.siddharth.commerce_order_engine.service;

import com.siddharth.commerce_order_engine.dto.ProductRequest;
import com.siddharth.commerce_order_engine.dto.ProductResponse;
import com.siddharth.commerce_order_engine.exception.ResourceNotFoundException;
import com.siddharth.commerce_order_engine.model.Product;
import com.siddharth.commerce_order_engine.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class ProductService {
    private final ProductRepository productRepository;

    @Transactional
    public ProductResponse createProduct(ProductRequest request){
        Product product = Product.builder()
                .name(request.name())
                .description(request.description())
                .price(request.price())
                .stockQuantity(request.stockQuantity())
                .category(request.category())
                .build();

        Product saved = productRepository.save(product);
        return toResponse(saved);
    }

    @Transactional(readOnly = true)
    public Page<ProductResponse> getAllProduct(String category, Pageable pageable){
        Page<Product> products = ( category != null && !category.isBlank())
                ? productRepository.findByCategoryIgnoreCase(category, pageable)
                : productRepository.findAll(pageable);

        return products.map(this::toResponse);
    }

    @Transactional(readOnly = true)
    @Cacheable(value ="products", key = "#id")
    public ProductResponse getProductById(Long id){
        Product product = productRepository.findById(id)
                .orElseThrow(()->new ResourceNotFoundException("Product not found with id: " + id));
        return toResponse(product);
    }

    @Transactional
    @CacheEvict(value = "products", key = "#id")
    public ProductResponse updateStock(Long id, int newStock){
        if(newStock <0){
            throw new IllegalArgumentException("Stock can not be negative");
        }
        Product product = productRepository.findById(id)
                .orElseThrow(()-> new ResourceNotFoundException("Product not found with id: " + id));
        product.setStockQuantity(newStock);
        return toResponse(productRepository.save(product));
    }

    private ProductResponse toResponse(Product product){
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStockQuantity(),
                product.getCategory(),
                product.getCreatedAt()
        );
    }
}
