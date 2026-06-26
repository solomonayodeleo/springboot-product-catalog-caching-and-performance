package com.caching.repository;

import com.caching.model.Product;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;
import java.util.List;

@Repository
public interface ProductRepository extends JpaRepository<Product, Long> {
    
    // Optimized endpoint fetches products, category, and reviews in a single query
    @Query("SELECT DISTINCT p FROM Product p JOIN FETCH p.category LEFT JOIN FETCH p.reviews")
    List<Product> findAllOptimized();

    // 1. Standard Page Pagination
    @Query("SELECT p FROM Product p JOIN FETCH p.category")
    org.springframework.data.domain.Page<Product> findAllProductsPaged(org.springframework.data.domain.Pageable pageable);

    // 2. Slice Pagination
    @Query("SELECT p FROM Product p JOIN FETCH p.category")
    org.springframework.data.domain.Slice<Product> findAllProductsSliced(org.springframework.data.domain.Pageable pageable);

    // 3. Keyset Pagination
    @Query("SELECT p FROM Product p JOIN FETCH p.category WHERE p.id > :lastId ORDER BY p.id ASC")
    List<Product> findProductsKeyset(@org.springframework.data.repository.query.Param("lastId") Long lastId, org.springframework.data.domain.Pageable pageable);
}
