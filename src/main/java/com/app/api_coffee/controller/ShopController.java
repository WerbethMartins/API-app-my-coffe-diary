package com.app.api_coffee.controller;

import com.app.api_coffee.dto.PageResponseDTO;
import com.app.api_coffee.dto.shop.ShopRequestDTO;
import com.app.api_coffee.dto.shop.ShopResponseDTO;
import com.app.api_coffee.security.JwtUtil;
import com.app.api_coffee.service.ShopService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static org.hibernate.dialect.SybaseASEDialect.MAX_PAGE_SIZE;

@Controller
@RequestMapping("/api/shops")
@RequiredArgsConstructor
public class ShopController {
    private final ShopService shopService;
    private final JwtUtil jwtUtil;

    /*
    * Listar cafeterias com paginação
    * */

    @GetMapping
    public ResponseEntity<PageResponseDTO<ShopResponseDTO>> getAllShops(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(shopService.getShopsPaginated(buildPageable(page, size)));
    }

    // Criar uma nova loja
    @PostMapping
    public ResponseEntity<ShopResponseDTO> createShop(@Valid @RequestBody ShopRequestDTO requestDTO) {
        ShopResponseDTO response = shopService.createShop(requestDTO);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    // Buscar por id
    @GetMapping("/{id}")
    public ResponseEntity<ShopResponseDTO> getShopById(@PathVariable Long id) {
        return ResponseEntity.ok(shopService.getShopById(id));
    }

    /*
    * Buscar loja por cidade
    * */
    @GetMapping("/city/{city}")
    public ResponseEntity<PageResponseDTO<ShopResponseDTO>> getShopsByCity(
            @PathVariable String city,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(shopService.getShopsByCity(city, buildPageable(page, size)));
    }

    // Busca por nome (parcial)
    @GetMapping("/search")
    public ResponseEntity<PageResponseDTO<ShopResponseDTO>> searchShops(
            @RequestParam String name,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {

        return ResponseEntity.ok(shopService.searchShopsByName(name, buildPageable(page, size)));
    }

    // Pageable com tamanho máximo, para ninguém pedir size=100000
    private Pageable buildPageable(int page, int size) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
        return PageRequest.of(safePage, safeSize, Sort.by("name").ascending());
    }

}
