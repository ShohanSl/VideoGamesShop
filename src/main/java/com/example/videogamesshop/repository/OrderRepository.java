package com.example.videogamesshop.repository;

import com.example.videogamesshop.entity.Order;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {

    @Query("""
            SELECT DISTINCT o
            FROM Order o
            JOIN FETCH o.user u
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.game
            WHERE u.id = :userId
            ORDER BY o.createdAt DESC, o.id DESC
            """)
    List<Order> findAllByUserIdWithItems(@Param("userId") Long userId);

    @Query("""
            SELECT DISTINCT o
            FROM Order o
            JOIN FETCH o.user
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.game
            ORDER BY o.createdAt DESC, o.id DESC
            """)
    List<Order> findAllWithItems();

    @Query("""
            SELECT DISTINCT o
            FROM Order o
            JOIN FETCH o.user
            LEFT JOIN FETCH o.items i
            LEFT JOIN FETCH i.game
            WHERE o.id = :id
            """)
    Optional<Order> findByIdWithItems(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT i.game.id
            FROM Order o
            JOIN o.items i
            WHERE o.user.id = :userId
              AND o.status = com.example.videogamesshop.entity.OrderStatus.PENDING
              AND i.game IS NOT NULL
            """)
    Set<Long> findPendingGameIdsByUserId(@Param("userId") Long userId);

    @Query("""
            SELECT COUNT(i) > 0
            FROM OrderItem i
            JOIN i.order o
            WHERE i.game.id = :gameId
              AND o.status <> com.example.videogamesshop.entity.OrderStatus.CANCELLED
            """)
    boolean existsNonCancelledOrderForGame(@Param("gameId") Long gameId);
}
