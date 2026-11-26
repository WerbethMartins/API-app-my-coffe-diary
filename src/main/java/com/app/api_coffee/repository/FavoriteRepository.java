package com.app.api_coffee.repository;

import com.app.api_coffee.model.Favorite;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface FavoriteRepository extends JpaRepository<Favorite, Long> {
    List<Favorite> findByUserId(Long userId);

    Optional<Favorite> findByUserIdAndShopId(Long userId, Long shopId);

    boolean existsByUserIdAndShopId(Long userId, Long shopId);

    void deleteByUserIdAndShopId(Long userId, Long shopId);
}
