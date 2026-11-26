package com.app.api_coffee.security;

import java.security.Principal;

public record AuthUser(Long id, String username) implements Principal {
    @Override
    public String getName() {
        return username;
    }
}