package com.app.api_coffee.service;

import com.app.api_coffee.dto.favorite.FavoriteDTO;
import com.app.api_coffee.exception.ResourceNotFoundException;
import com.app.api_coffee.model.Favorite;
import com.app.api_coffee.model.Shop;
import com.app.api_coffee.model.User;
import com.app.api_coffee.repository.FavoriteRepository;
import com.app.api_coffee.repository.ShopRepository;
import com.app.api_coffee.repository.UserRepository;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class FavoriteService {

    private final FavoriteRepository favoriteRepository;
    private final UserRepository userRepository;
    private final ShopRepository shopRepository;

    @Transactional()
    public FavoriteDTO addFavorite(Long userId, Long shopId){
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("User not found!"));

        Shop shop = shopRepository.findById(shopId)
                .orElseThrow(() -> new ResourceNotFoundException("Shop not found!"));

        // Verifica se já favorito
        if(favoriteRepository.existsByUserIdAndShopId(userId, shopId)){
            throw new RuntimeException("This shop already exist!");
        }

        Favorite favorite = Favorite.builder()
                .user(user)
                .shop(shop)
                .createdAt(LocalDateTime.now())
                .build();
        Favorite saved = favoriteRepository.save(favorite);

        return convertToDTO(saved);
    }

    @Transactional
    public void removeFavorite(Long userId, Long shopId){
        if(!favoriteRepository.existsByUserIdAndShopId(userId, shopId)){
            throw new ResourceNotFoundException("Favorite not found!");
        }

        favoriteRepository.deleteByUserIdAndShopId(userId, shopId);
    }

    @Transactional()
    public List<FavoriteDTO> getUserFavorites(Long userId){
        List<Favorite> favorites = favoriteRepository.findByUserId(userId);
        return favorites.stream()
                .map(this::convertToDTO)
                .collect(Collectors.toList());
    }

    private FavoriteDTO convertToDTO(Favorite favorite) {
        Shop shop = favorite.getShop();
        return FavoriteDTO.builder()
                .id(favorite.getId())
                .shopId(shop.getId())
                .shopName(shop.getName())
                .shopAddress(shop.getAddress())
                .shopAverageScore(shop.getCoffeeRecords().isEmpty() ? null :
                        Math.round(shop.getCoffeeRecords().stream()
                                .mapToInt(cr -> cr.getRating())
                                .average()
                                .orElse(0.0) * 10.0) / 10.0)
                .createdAt(favorite.getCreatedAt())
                .build();
    }
}

