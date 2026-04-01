package com.fun.Shopyra.Repository;


import com.fun.Shopyra.Models.Cart;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.repository.query.Param;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface CartRepository extends JpaRepository<Cart, Long> {
    Optional<Cart> findByUserId(Long userId);

    @Modifying
    @Query(value = "delete from cart_items where product_id = :productId", nativeQuery = true)
    void deleteCartItemsByProductId(@Param("productId") Long productId);
}
