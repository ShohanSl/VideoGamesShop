package com.example.videogamesshop.repository;

import com.example.videogamesshop.entity.User;
import com.example.videogamesshop.entity.UserRole;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByUsername(String username);
    boolean existsByUsernameIgnoreCase(String username);
    List<User> findAllByRoleOrderByUsernameAsc(UserRole role);
    Optional<User> findByIdAndRole(Long id, UserRole role);
    long countByRole(UserRole role);

    @Query("""
            SELECT DISTINCT u
            FROM User u
            LEFT JOIN FETCH u.games g
            LEFT JOIN FETCH g.developer
            LEFT JOIN FETCH g.publisher
            LEFT JOIN FETCH g.categories
            WHERE u.id = :id
            """)
    Optional<User> findByIdWithGames(@Param("id") Long id);

    @Query("""
            SELECT DISTINCT u
            FROM User u
            LEFT JOIN FETCH u.games g
            LEFT JOIN FETCH g.developer
            LEFT JOIN FETCH g.publisher
            LEFT JOIN FETCH g.categories
            WHERE u.id = :id AND u.role = :role
            """)
    Optional<User> findByIdAndRoleWithGames(@Param("id") Long id, @Param("role") UserRole role);
}
