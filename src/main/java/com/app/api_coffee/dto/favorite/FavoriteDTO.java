package com.app.api_coffee.dto.favorite;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class FavoriteDTO {
    private Long id;
    private Long shopId;
    private String shopName;
    private String shopAddress;
    private Double shopAverageScore;
    private LocalDateTime createdAt;

}
