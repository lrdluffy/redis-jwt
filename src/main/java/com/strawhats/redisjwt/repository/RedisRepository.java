package com.strawhats.redisjwt.repository;

import lombok.RequiredArgsConstructor;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Repository;

import java.util.concurrent.TimeUnit;

@RequiredArgsConstructor
@Repository
public class RedisRepository {

    private static final String BLACKLIST_KEY = "blacklist";

    private final RedisTemplate<String, Object> redisTemplate;

    public void addToBlacklist(String token, Long expirationTime) {
        redisTemplate.opsForValue().set(BLACKLIST_KEY + ":" + token, "blacklisted",
                expirationTime, TimeUnit.MILLISECONDS);
    }

    public boolean isBlackListed(String token) {
        return redisTemplate.hasKey(BLACKLIST_KEY + ":" + token);
    }

    public void saveUserSession(String username, String token, long expirationTime) {
        redisTemplate.opsForValue().set("session:" + username, token,
                expirationTime, TimeUnit.MILLISECONDS);
    }

    public String getUserSession(String username) {
        return (String) redisTemplate.opsForValue().get("session:" + username);
    }


}
