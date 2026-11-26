package com.app.api_coffee.repository;

import com.app.api_coffee.model.CoffeeRecord;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CoffeeRecordRepository extends JpaRepository<CoffeeRecord, Long> {

    // Busca registro de um usuário ordenados por data
    List<CoffeeRecord> findByUserIdOrderByRecordedAtDesc(Long userId);

    // Busca registro com nota maior ou igual a X (ex: nota >= 4)
    List<CoffeeRecord> findByNotesGreaterThanEqual(Long userId,Integer rating);

    // Buscar café pelo título
    List<CoffeeRecord> findByTitle(String title);

    // Contar quantos cafés um usuário já registrou
    long countByUserId(Long userId);

    @EntityGraph(attributePaths = {"user", "shop"})
    Optional<CoffeeRecord> findByIdAndUserId(Long id, Long userId);

    @EntityGraph(attributePaths = {"user", "shop"})
    List<CoffeeRecord> findByUserIdAndTitleContainingIgnoreCase(Long userId, String title);

    Page<CoffeeRecord> findByUserIdOrderByRecordedAtDesc(Long userId, Pageable pageable);
}
