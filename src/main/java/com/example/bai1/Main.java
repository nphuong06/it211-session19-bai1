package com.example.bai1;

import io.jsonwebtoken.Claims;

import java.util.Date;
import java.util.concurrent.TimeUnit;

public class Main {
    public static void main(String[] args) {
        TokenService tokenService = new TokenService();
        String token = tokenService.generateToken("admin");
        Claims payload = tokenService.getPayload(token);
        Date issuedAt = payload.getIssuedAt();
        Date expiration = payload.getExpiration();
        long diffMillis = expiration.getTime() - issuedAt.getTime();
        long diffMinutes = TimeUnit.MILLISECONDS.toMinutes(diffMillis);
        System.out.println(diffMinutes);
    }
}
