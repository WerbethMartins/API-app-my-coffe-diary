package com.app.api_coffee.service;

import com.app.api_coffee.dto.PageResponseDTO;
import com.app.api_coffee.dto.shop.ShopRequestDTO;
import com.app.api_coffee.dto.shop.ShopResponseDTO;
import com.app.api_coffee.exception.ConflictException;
import com.app.api_coffee.exception.ResourceNotFoundException;
import com.app.api_coffee.model.Shop;
import com.app.api_coffee.repository.ShopRepository;
import com.app.api_coffee.repository.ShopRepository.ShopStats;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class ShopService {

    private final ShopRepository shopRepository;

    // Retorna a loja existente (mesmo nome + cidade) ou cria uma nova
    @Transactional
    public Shop findOrCreateShop(ShopRequestDTO dto) {
        String name = requireText(dto.getName(), "O nome da loja é obrigatório");
        String city = requireText(dto.getCity(), "A cidade da loja é obrigatória");

        return shopRepository.findByNameIgnoreCaseAndCityIgnoreCase(name, city)
                .orElseGet(() -> createNewShop(dto));
    }

    // Uso interno: devolve a entidade
    @Transactional(readOnly = true)
    public Shop getShopEntityById(Long id) {
        return shopRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Loja não encontrada: " + id));
    }

    @Transactional
    public ShopResponseDTO createShop(ShopRequestDTO dto) {
        String name = requireText(dto.getName(), "O nome da loja é obrigatório");
        String city = requireText(dto.getCity(), "A cidade da loja é obrigatória");

        if (shopRepository.findByNameIgnoreCaseAndCityIgnoreCase(name, city).isPresent()) {
            throw new ResponseStatusException(HttpStatus.CONFLICT,
                    "Já existe uma loja com esse nome nessa cidade");
        }
        return toResponseDTOs(List.of(createNewShop(dto))).get(0);
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<ShopResponseDTO> getShopsPaginated(Pageable pageable) {
        return toPageResponse(shopRepository.findAll(pageable));
    }

    @Transactional(readOnly = true)
    public ShopResponseDTO getShopById(Long id) {
        return toResponseDTOs(List.of(getShopEntityById(id))).get(0);
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<ShopResponseDTO> getShopsByCity(String city, Pageable pageable) {
        return toPageResponse((Page<Shop>) shopRepository.findByCityIgnoreCase(city.trim(), pageable));
    }

    @Transactional(readOnly = true)
    public PageResponseDTO<ShopResponseDTO> searchShopsByName(String name, Pageable pageable) {
        return toPageResponse(shopRepository.findByNameContainingIgnoreCase(name.trim(), pageable));
    }

    // ---------- auxiliares ----------

    private Shop createNewShop(ShopRequestDTO dto) {
        Shop shop = Shop.builder()
                .name(dto.getName().trim())
                .city(dto.getCity().trim())
                .address(dto.getAddress())
                .description(dto.getDescription())
                .phone(dto.getPhone())
                .imageUrl(dto.getImageUrl())
                .build();
        return shopRepository.save(shop);
    }

    private String requireText(String value, String message) {
        if (value == null || value.isBlank()) {
            throw new ConflictException(message);
        }
        return value.trim();
    }

    private PageResponseDTO<ShopResponseDTO> toPageResponse(Page<Shop> page) {
        return PageResponseDTO.<ShopResponseDTO>builder()
                .content(toResponseDTOs(page.getContent()))
                .pageNumber(page.getNumber())
                .pageSize(page.getSize())
                .totalElements(page.getTotalElements())
                .totalPages(page.getTotalPages())
                .isLast(page.isLast())
                .build();
    }

    // Uma única consulta de estatísticas para a lista inteira (sem N+1)
    private List<ShopResponseDTO> toResponseDTOs(List<Shop> shops) {
        if (shops.isEmpty()) return List.of();

        List<Long> ids = shops.stream().map(Shop::getId).toList();
        Map<Long, ShopStats> stats = shopRepository.findStatsByShopIds(ids).stream()
                .collect(Collectors.toMap(ShopStats::getShopId, Function.identity()));

        return shops.stream()
                .map(shop -> toResponseDTO(shop, stats.get(shop.getId())))
                .toList();
    }

    private ShopResponseDTO toResponseDTO(Shop shop, ShopStats stats) {
        Double average = stats != null ? stats.getAverage() : null;

        return ShopResponseDTO.builder()
                .id(shop.getId())
                .name(shop.getName())
                .address(shop.getAddress())
                .description(shop.getDescription())
                .city(shop.getCity())
                .phone(shop.getPhone())
                .imageUrl(shop.getImageUrl())
                .totalCoffeesRegistered(stats != null ? stats.getTotal().intValue() : 0)
                .notaMedia(average != null ? Math.round(average * 10.0) / 10.0 : null)
                .build();
    }
}