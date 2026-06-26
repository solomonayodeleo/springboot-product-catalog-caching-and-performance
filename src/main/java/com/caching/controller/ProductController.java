package com.caching.controller;

import com.caching.dto.ProductDTO;
import com.caching.service.ProductService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@CrossOrigin(origins = "*") // Enable frontend access
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    /**
     * 1. ENDPOINT TO GET PRODUCTS TOGETHER WITH ITS CATEGORY AND REVIEWS (SLOW, WITH N+1)
     */
    @GetMapping("/slow")
    public ResponseEntity<List<ProductDTO>> getProductsSlow() {
        return ResponseEntity.ok(productService.getProductsSlow());
    }

    /**
     * 2. ENDPOINT TO GET PRODUCTS TOGETHER WITH ITS CATEGORY AND REVIEWS (FAST, WITH OPTIMIZED QUERY)
     */
    @GetMapping("/optimized")
    public ResponseEntity<List<ProductDTO>> getProductsOptimized() {
        return ResponseEntity.ok(productService.getProductsOptimized());
    }

    /**
     * 3. ENDPOINT TO GET PRODUCTS TOGETHER WITH ITS CATEGORY AND REVIEWS (FAST, USING INMEMORY CACHE)
     */
    @GetMapping("/cached/in-memory")
    public ResponseEntity<List<ProductDTO>> getProductsCachedInMemory() {
        return ResponseEntity.ok(productService.getProductsCachedInMemory());
    }

    /**
     * 5. ENDPOINT TO UPDATE PRODUCT AND UPDATE THE CACHE WITH THE NEW PRODUCT INFORMATION
     */
    @PutMapping("/{id}")
    public ResponseEntity<ProductDTO> updateProduct(@PathVariable Long id, @RequestBody ProductDTO productDTO) {
        return ResponseEntity.ok(productService.updateProduct(id, productDTO));
    }

    /**
     * 6. ENDPOINT TO READ A PRODUCT FROM REDIS USING REDIS KEY
     */
    @GetMapping("/redis/{id}")
    public ResponseEntity<ProductDTO> getProductFromRedis(@PathVariable Long id) {
        try {
            return ResponseEntity.ok(productService.getProductFromRedis(id));
        } catch (IllegalArgumentException e) {
            return ResponseEntity.notFound().build();
        }
    }
}
