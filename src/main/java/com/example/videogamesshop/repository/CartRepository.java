package com.example.videogamesshop.repository;

import com.example.videogamesshop.entity.CartItem;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CartRepository extends JpaRepository<CartItem, Long> {

    @Query("""
            SELECT c
            FROM CartItem c
            JOIN FETCH c.game g
            LEFT JOIN FETCH g.developer
            LEFT JOIN FETCH g.publisher
            WHERE c.user.id = :userId
            ORDER BY c.addedAt DESC, c.id DESC
            """)
    List<CartItem> findAllByUserIdWithGameDetails(@Param("userId") Long userId);

    Optional<CartItem> findByUserIdAndGameId(Long userId, Long gameId);

    boolean existsByUserIdAndGameId(Long userId, Long gameId);

    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM CartItem c WHERE c.user.id = :userId")
    void deleteAllByUserId(@Param("userId") Long userId);

    @Modifying(clearAutomatically = true)
    @Query("DELETE FROM CartItem c WHERE c.game.id = :gameId")
    void deleteAllByGameId(@Param("gameId") Long gameId);
}
