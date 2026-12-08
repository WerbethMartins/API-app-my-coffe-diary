package com.app.api_coffee.controller;

import com.app.api_coffee.dto.PageResponseDTO;
import com.app.api_coffee.dto.coffee.CoffeeRecordRequestDTO;
import com.app.api_coffee.dto.coffee.CoffeeRecordResponseDTO;
import com.app.api_coffee.security.AuthUser;
import com.app.api_coffee.security.JwtUtil;
import com.app.api_coffee.service.CoffeeRecordService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/coffee-records")
@RequiredArgsConstructor
public class CoffeeRecordController {

    private final CoffeeRecordService coffeeRecordService;
    private final JwtUtil jwtUtil;

    // Criar um novo registro de caféS

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CoffeeRecordResponseDTO> createRecord(
            @AuthenticationPrincipal AuthUser user,
            @Valid @ModelAttribute CoffeeRecordRequestDTO requestDTO) {

        Long userId = user.id();

        CoffeeRecordResponseDTO response = coffeeRecordService.createRecord(userId, requestDTO);
        return new ResponseEntity<>(response, HttpStatus.CREATED);
    }

    /*
    * Lista os cafés por página
    * */

    @GetMapping
    public ResponseEntity<PageResponseDTO<CoffeeRecordResponseDTO>> getMyRecordsByPage(
            @AuthenticationPrincipal AuthUser user,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size  
){
        Long userId = user.id();

        Pageable pageable = PageRequest.of(page, size, Sort.by("recordedAt").descending());

        PageResponseDTO<CoffeeRecordResponseDTO> responseDTO =
                coffeeRecordService.getRecordsByUserPaginated(userId, pageable);

        return ResponseEntity.ok(responseDTO);
    }

    /*
    * Buscar os registros específico por Id
    * */

    @GetMapping("/{id}")
    public ResponseEntity<CoffeeRecordResponseDTO> getRecordById(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser user
    ) {

        Long userId = user.id();

        return ResponseEntity.ok(coffeeRecordService.findById(id, userId));
    }

    // Buscar café por titulo
    @GetMapping("/{title}")
    public ResponseEntity<List<CoffeeRecordResponseDTO>> getRecordByTitle(
            @PathVariable String title,
            @AuthenticationPrincipal AuthUser user
    ){
        Long userId = user.id();

        List<CoffeeRecordResponseDTO> records = coffeeRecordService.searchByTitle(userId, title);

        return ResponseEntity.ok(records);
    }

    // Atualizar um registro de café existente
    @PutMapping(value = "/{id}", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<CoffeeRecordResponseDTO> updateRecord(
            @PathVariable Long id,
            @AuthenticationPrincipal AuthUser user,
            @Valid @ModelAttribute CoffeeRecordRequestDTO requestDTO) {

        Long userId = user.id();

        return coffeeRecordService.updateCoffee(id, userId, requestDTO)
                .map(ResponseEntity::ok)
                .orElse(ResponseEntity.notFound().build());
    }

    /*
    * Deletar um registro
    * */

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteRecord(
            @PathVariable Long id,
            @RequestHeader("user-id") Long userId
    ){
        coffeeRecordService.deleteRecord(id, userId);
        return ResponseEntity.noContent().build();
    }


}
