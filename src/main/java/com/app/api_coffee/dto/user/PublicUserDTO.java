package com.app.api_coffee.dto.user;

public record PublicUserDTO (
    Long id,
    String username,
    String fullName,
    String profilePictureUrl
) {}
