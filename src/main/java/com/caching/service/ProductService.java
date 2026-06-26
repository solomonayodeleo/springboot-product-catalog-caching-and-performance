package com.caching.service;

import com.caching.dto.CategoryDTO;
import com.caching.dto.ProductDTO;
import com.caching.dto.ReviewDTO;
import com.caching.model.Category;
import com.caching.model.Product;
import com.caching.model.Review;
import com.caching.repository.CategoryRepository;
import com.caching.repository.ProductRepository;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final RedisTemplate<String, Object> redisTemplate;

    public ProductService(ProductRepository productRepository, 
                          CategoryRepository categoryRepository,
                          RedisTemplate<String, Object> redisTemplate) {
        this.productRepository = productRepository;
        this.categoryRepository = categoryRepository;
        this.redisTemplate = redisTemplate;
    }

    /**
     * 1. GET PRODUCTS (SLOW, WITH N+1)
     * Fetches products normally, then accesses lazy collections for each product.
     */
    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsSlow() {
        List<Product> products = productRepository.findAll();
        List<ProductDTO> dtos = new ArrayList<>();

        for (Product product : products) {
            // Accessing category name (Lazy loader query 1)
            Category category = product.getCategory();
            CategoryDTO categoryDTO = null;
            if (category != null) {
                categoryDTO = CategoryDTO.builder()
                        .id(category.getId())
                        .name(category.getName())
                        .build();
            }

            // Accessing reviews collection (Lazy loader query 2)
            List<ReviewDTO> reviewDTOs = new ArrayList<>();
            for (Review r : product.getReviews()) {
                reviewDTOs.add(ReviewDTO.builder()
                        .id(r.getId())
                        .content(r.getContent())
                        .rating(r.getRating())
                        .build());
            }

            dtos.add(ProductDTO.builder()
                    .id(product.getId())
                    .name(product.getName())
                    .price(product.getPrice())
                    .category(categoryDTO)
                    .reviews(reviewDTOs)
                    .build());
        }
        return dtos;
    }

    /**
     * 2. GET PRODUCTS (FAST, WITH OPTIMIZED QUERY)
     * Uses JOIN FETCH to load products, categories, and reviews in a single DB query.
     */
    @Transactional(readOnly = true)
    public List<ProductDTO> getProductsOptimized() {

        List<Product> products = productRepository.findAllOptimized();
        return products.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    /**
     * 3. GET PRODUCTS (FAST, USING IN-MEMORY CACHE)
     * Uses Spring Boot In-Memory Cache (ConcurrentMapCache).
     */
    @Cacheable(value = "products-memory", cacheManager = "inMemoryCacheManager")
    public List<ProductDTO> getProductsCachedInMemory() {
        return getProductsOptimized();
    }

    /**
     * 5. UPDATE PRODUCT AND UPDATE THE CACHE WITH THE NEW PRODUCT INFORMATION
     * Updates the product in the DB, evicts the in-memory cache, and updates Redis directly.
     */
    @Transactional
    @CacheEvict(value = "products-memory", allEntries = true, cacheManager = "inMemoryCacheManager")
    public ProductDTO updateProduct(Long id, ProductDTO updateDTO) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + id));

        product.setName(updateDTO.getName());
        product.setPrice(updateDTO.getPrice());

        if (updateDTO.getCategory() != null && updateDTO.getCategory().getId() != null) {
            Category category = categoryRepository.findById(updateDTO.getCategory().getId())
                    .orElseThrow(() -> new IllegalArgumentException("Category not found"));
            product.setCategory(category);
        }

        Product savedProduct = productRepository.save(product);
        ProductDTO savedDTO = convertToDTO(savedProduct);

        // Update the cache directly in Redis using the key: product::[id]
        String redisKey = "product::" + id;
        redisTemplate.opsForValue().set(redisKey, savedDTO);

        return savedDTO;
    }

    /**
     * 6. READ A PRODUCT FROM REDIS USING REDIS KEY
     * Fetches directly from Redis using keys like product::[id].
     * Fallback to DB (Cache-Aside pattern) if not cached.
     */
    public ProductDTO getProductFromRedis(Long id) {
        String redisKey = "product::" + id;
        
        // Direct read from Redis using the key
        ProductDTO cachedProduct = (ProductDTO) redisTemplate.opsForValue().get(redisKey);
        
        if (cachedProduct != null) {
            return cachedProduct;
        }

        // Cache miss: Load from DB, serialize and write back to Redis, then return
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found with id: " + id));
        
        ProductDTO productDTO = convertToDTO(product);
        redisTemplate.opsForValue().set(redisKey, productDTO);
        
        return productDTO;
    }

    // Helper: Map Entity to DTO without lazy side-effects (since query should have pre-fetched data)
    private ProductDTO convertToDTO(Product product) {
        CategoryDTO categoryDTO = null;
        if (product.getCategory() != null) {
            categoryDTO = CategoryDTO.builder()
                    .id(product.getCategory().getId())
                    .name(product.getCategory().getName())
                    .build();
        }

        List<ReviewDTO> reviewDTOs = new ArrayList<>();
        if (product.getReviews() != null) {
            for (Review r : product.getReviews()) {
                reviewDTOs.add(ReviewDTO.builder()
                        .id(r.getId())
                        .content(r.getContent())
                        .rating(r.getRating())
                        .build());
            }
        }

        return ProductDTO.builder()
                .id(product.getId())
                .name(product.getName())
                .price(product.getPrice())
                .category(categoryDTO)
                .reviews(reviewDTOs)
                .build();
    }
}
