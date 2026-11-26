package com.app.api_coffee.repository;

import com.app.api_coffee.model.Shop;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

@Repository
public interface ShopRepository extends JpaRepository<Shop, Long> {

    // Busca lojas por cidade
    List<Shop> findByCityIgnoreCase(String city, Pageable pageable);

    Optional<Shop> findByNameIgnoreCaseAndCityIgnoreCase(String name, String city);

    // Listar lojas e paginação
    Page<Shop> findByNameContainingIgnoreCase(String name, Pageable pageable);

    @Query("""
        select r.shop.id as shopId, count(r) as total, avg(r.rating) as average
        from CoffeeRecord r
        where r.shop.id in :ids
        group by r.shop.id
    """)
    List<ShopStats> findStatsByShopIds(@Param("ids") Collection<Long> ids);

    interface ShopStats {
        Long getShopId();
        Long getTotal();
        Double getAverage();
    }
}
