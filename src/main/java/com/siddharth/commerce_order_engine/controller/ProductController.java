package com.siddharth.commerce_order_engine.controller;

import com.siddharth.commerce_order_engine.dto.ProductRequest;
import com.siddharth.commerce_order_engine.dto.ProductResponse;
import com.siddharth.commerce_order_engine.service.ProductService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springdoc.core.annotations.ParameterObject;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.web.PageableDefault;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api.products")
@RequiredArgsConstructor
public class ProductController {

    private final ProductService productService;

    @PostMapping
    public ResponseEntity<ProductResponse> createProduct (@Valid @RequestBody ProductRequest request){
        ProductResponse created = productService.createProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    public ResponseEntity<Page<ProductResponse>> getProducts(@RequestParam(required= false) String category,
                                                             @ParameterObject @PageableDefault(size = 10, sort="id") Pageable pageable){
        return ResponseEntity.ok(productService.getAllProduct(category,pageable));
    }

    @GetMapping("/{id}")
    public ResponseEntity<ProductResponse> getProductById(@PathVariable Long id){
        return ResponseEntity.ok(productService.getProductById(id));
    }

    @PatchMapping("/{id}/stock")
    public ResponseEntity<ProductResponse> updateStock(@PathVariable Long id, @RequestParam int quantity){
        return ResponseEntity.ok(productService.updateStock(id, quantity));
    }

}
