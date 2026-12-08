package com.app.api_coffee.service;

import com.app.api_coffee.dto.PageResponseDTO;
import com.app.api_coffee.dto.coffee.CoffeeRecordRequestDTO;
import com.app.api_coffee.dto.coffee.CoffeeRecordResponseDTO;
import com.app.api_coffee.dto.shop.ShopRequestDTO;
import com.app.api_coffee.enums.DrinkType;
import com.app.api_coffee.exception.ConflictException;
import com.app.api_coffee.exception.ResourceNotFoundException;
import com.app.api_coffee.model.CoffeeRecord;
import com.app.api_coffee.model.Shop;
import com.app.api_coffee.model.User;
import com.app.api_coffee.repository.CoffeeRecordRepository;
import com.app.api_coffee.repository.UserRepository;
import com.app.api_coffee.storage.FileStorageService;
import jakarta.transaction.Transactional;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class CoffeeRecordService {

    private static final String IMAGE_FOLDER = "coffee-images";

    private final CoffeeRecordRepository coffeeRecordRepository;
    private final UserRepository userRepository;
    private final ShopService shopService;
    private final FileStorageService fileStorageService;

    @Value("${app.upload.dir:uploads/coffee-images}")
    private String uploadDir;

    // Lista de cafés com paginação
    @Transactional
    public PageResponseDTO<CoffeeRecordResponseDTO> getRecordsByUserPaginated(Long userId, Pageable pageable){
        Page<CoffeeRecord> page = coffeeRecordRepository.findByUserIdOrderByRecordedAtDesc(userId, pageable);

        List<CoffeeRecordResponseDTO> content = page.getContent().stream()
                .map(this::convertToResponseDTO)
                .collect(Collectors.toList());

        return PageResponseDTO.<CoffeeRecordResponseDTO>builder()
                .content(content)
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    /* Cria um novo registro de café */
    @Transactional
    public CoffeeRecordResponseDTO createRecord(Long userId, CoffeeRecordRequestDTO dto){
        // Busca o usuário e lança uma exceção se não encontrar
        User user = userRepository.findById(userId)
                .orElseThrow(() -> new ResourceNotFoundException("Usuário não encontrado!" + userId));

        // Resolver a loja antes de qualquer Efeito Colateral
        Shop shop = resolveShop(dto);

        // Mapeamento manual do DTO para entity
        CoffeeRecord coffeeRecord = new CoffeeRecord();
        coffeeRecord.setTitle(dto.getTitle());
        coffeeRecord.setTastingNotes(dto.getTastingNotes());
        coffeeRecord.setNotes(dto.getNotes());
        coffeeRecord.setRating(dto.getRating());
        coffeeRecord.setPrice(dto.getPrice());
        coffeeRecord.setOrigin(dto.getOrigin());
        coffeeRecord.setDrinkType(parseDrinkType(dto.getDrinkType()));
        coffeeRecord.setShop(shop);
        coffeeRecord.setUser(user);

        String imageUrl = null;
        if (dto.getImage() != null && !dto.getImage().isEmpty()) {
            imageUrl = fileStorageService.uploadFile(dto.getImage(), IMAGE_FOLDER);
            coffeeRecord.setImageUrl(imageUrl);
        }

        // Converter String para Enum
        if(dto.getDrinkType() != null && !dto.getDrinkType().isBlank()){
            try {
                coffeeRecord.setDrinkType(DrinkType.valueOf(dto.getDrinkType().toUpperCase()));
            }catch (IllegalArgumentException e) {
                coffeeRecord.setDrinkType(DrinkType.OUTRO);
            }
        }

        try {
            return convertToResponseDTO(coffeeRecordRepository.save(coffeeRecord));
        } catch (RuntimeException e) {
            if (imageUrl != null) {
                fileStorageService.deleteFile(imageUrl); // evita arquivo órfão
            }
            throw e;
        }

    }

    // Busca um registro específico por ID
    @Transactional()
    public CoffeeRecordResponseDTO findById(Long id, Long userId){
        return convertToResponseDTO(getOwnedRecord(id, userId));
    }

    @Transactional()
    public List<CoffeeRecordResponseDTO> searchByTitle(Long userId, String title) {
        return coffeeRecordRepository
                .findByUserIdAndTitleContainingIgnoreCase(userId, title.trim())
                .stream()
                .map(this::convertToResponseDTO)
                .toList();
    }

    @Transactional
    public Optional<CoffeeRecordResponseDTO> updateCoffee(Long recordId, Long userId, CoffeeRecordRequestDTO dto) {
        CoffeeRecord existingRecord = getOwnedRecord(recordId, userId);

        // Atualiza os campos do registro existente
        existingRecord.setTitle(dto.getTitle());
        existingRecord.setTastingNotes(dto.getTastingNotes());
        existingRecord.setNotes(dto.getNotes());
        existingRecord.setRating(dto.getRating());
        existingRecord.setPrice(dto.getPrice());
        existingRecord.setOrigin(dto.getOrigin());
        existingRecord.setDrinkType(parseDrinkType(dto.getDrinkType()));

        // Resolver a loja antes de qualquer Efeito Colateral
        Shop shop = resolveShop(dto);
        existingRecord.setShop(shop);

        // Atualiza a imagem se fornecida
        if (dto.getImage() != null && !dto.getImage().isEmpty()) {
            String oldImageUrl = existingRecord.getImageUrl();
            String newImageUrl = fileStorageService.uploadFile(dto.getImage(), IMAGE_FOLDER);
            existingRecord.setImageUrl(newImageUrl);

            // Remove a imagem antiga se existir
            if (oldImageUrl != null) {
                fileStorageService.deleteFile(oldImageUrl);
            }
        }

        CoffeeRecord updatedRecord = coffeeRecordRepository.save(existingRecord);
        return Optional.of(convertToResponseDTO(updatedRecord));
    }

    // Deletar um registro somente se pertencer ao usuário
    @Transactional
    public void deleteRecord(Long recordId, Long userId) {
        CoffeeRecord record = getOwnedRecord(recordId, userId);
        String imageUrl = record.getImageUrl();

        coffeeRecordRepository.delete(record);

        if (imageUrl != null) {
            fileStorageService.deleteFile(imageUrl);
        }
    }

    // Metodo auxiliar para converter Entiry -> ResponseDTO
    private CoffeeRecordResponseDTO convertToResponseDTO(CoffeeRecord coffeeRecord){
        String imageUrl = coffeeRecord.getImageUrl();
        String fullImageUrl = null;

        if (imageUrl != null && !imageUrl.isEmpty()) {
            fullImageUrl = "http://localhost:8080" + imageUrl;   // Em produção você vai mudar isso
        }

        return CoffeeRecordResponseDTO.builder()
                .id(coffeeRecord.getId())
                .title(coffeeRecord.getTitle())
                .tastingNotes(coffeeRecord.getTastingNotes())
                .notes(coffeeRecord.getNotes())
                .rating(coffeeRecord.getRating())
                .price(coffeeRecord.getPrice())
                .drinkType(coffeeRecord.getDrinkType() != null ? coffeeRecord.getDrinkType().name() : null)
                .origin(coffeeRecord.getOrigin())
                .imageUrl(imageUrl)
                .fullImageUrl(fullImageUrl)
                .recordedAt(coffeeRecord.getRecordedAt())
                .userId(coffeeRecord.getUser().getId())
                .username(coffeeRecord.getUser().getUsername())
                .shopId(coffeeRecord.getShop() != null ? coffeeRecord.getShop().getId() : null)
                .shopName(coffeeRecord.getShop() != null ? coffeeRecord.getShop().getName() : null)
                .shopAddress(coffeeRecord.getShop() != null ? coffeeRecord.getShop().getAddress() : null)
                .build();
    }

    // Busca o registro SOMENTE se pertencer ao usuário (404 caso contrário)
    private CoffeeRecord getOwnedRecord(Long id, Long userId) {
        return coffeeRecordRepository.findByIdAndUserId(id, userId)
                .orElseThrow(() -> new ResourceNotFoundException("Registro de café não encontrado: " + id));
    }

    private Shop resolveShop(CoffeeRecordRequestDTO dto) {
        if (dto.getShopId() != null) {
            return shopService.getShopEntityById(dto.getShopId());
        }
        if (dto.getShopName() == null || dto.getShopName().isBlank()) {
            throw new ConflictException("Informe shopId ou shopName");
        }
        ShopRequestDTO shopRequest = ShopRequestDTO.builder()
                .name(dto.getShopName().trim())
                .city(dto.getShopCity())
                .build();
        return shopService.findOrCreateShop(shopRequest);
    }

    private DrinkType parseDrinkType(String value) {
        if (value == null || value.isBlank()) return null;
        try {
            return DrinkType.valueOf(value.trim().toUpperCase());
        } catch (IllegalArgumentException e) {
            return DrinkType.OUTRO;
        }
    }
}
