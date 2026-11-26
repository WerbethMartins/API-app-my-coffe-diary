package com.app.api_coffee.controller;

import com.app.api_coffee.dto.favorite.FavoriteDTO;
import com.app.api_coffee.security.AuthUser;
import com.app.api_coffee.security.JwtUtil;
import com.app.api_coffee.service.FavoriteService;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/favorites")
@RequiredArgsConstructor
public class FavoriteController {

    private final FavoriteService favoriteService;
    private final JwtUtil jwtUtil;

    @PostMapping("/{shopId}")
    public ResponseEntity<FavoriteDTO> addFavorite(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long shopId
    ){
        Long userId = user.id();
        favoriteService.addFavorite(userId, shopId);
        return ResponseEntity.noContent().build();
    }

    @DeleteMapping("/{shopId}")
    public ResponseEntity<Void> removeFavorite(
            @AuthenticationPrincipal AuthUser user,
            @PathVariable Long shopId
    ){
        Long userId = user.id();
        favoriteService.removeFavorite(userId, shopId);
        return ResponseEntity.noContent().build();
    }

    @GetMapping
    public ResponseEntity<List<FavoriteDTO>> getMyFavorites(
            @AuthenticationPrincipal AuthUser user)
    {

        Long userId = user.id();
        List<FavoriteDTO> favorites = favoriteService.getUserFavorites(userId);
        return ResponseEntity.ok(favorites);
    }

}
