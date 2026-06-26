package com.caching.repository;

import com.caching.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    
    // Slow endpoint will use standard findAll() from JpaRepository
    
    // Optimized endpoint fetches products, category, and reviews in a single query
    @Query("SELECT DISTINCT p FROM Product p JOIN FETCH p.category LEFT JOIN FETCH p.reviews")
    List<Product> findAllOptimized();
}
