package com.lingque.geo.user.dto;

public record LoginResponse(
    String token,
    UserResponse user
) {
}
