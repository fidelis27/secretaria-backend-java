package com.fidelis.secretaria.security;

public record LocalUserPrincipal(
        String id,
        String name,
        String email,
        String authSub,
        String status,
        boolean superAdmin) {
}
