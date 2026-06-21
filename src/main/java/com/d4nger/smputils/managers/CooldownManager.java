package com.d4nger.smputils.managers;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public final class CooldownManager {

    private final Map<UUID, Map<String, Long>> cooldowns = new ConcurrentHashMap<>();

    public boolean hasCooldown(UUID playerId, String key) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) {
            return false;
        }
        Long expiry = playerCooldowns.get(key);
        if (expiry == null) {
            return false;
        }
        if (System.currentTimeMillis() >= expiry) {
            playerCooldowns.remove(key);
            return false;
        }
        return true;
    }

    public long getRemainingMillis(UUID playerId, String key) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns == null) {
            return 0;
        }
        Long expiry = playerCooldowns.get(key);
        if (expiry == null) {
            return 0;
        }
        return Math.max(0, expiry - System.currentTimeMillis());
    }

    public void setCooldown(UUID playerId, String key, long durationMillis) {
        cooldowns.computeIfAbsent(playerId, k -> new ConcurrentHashMap<>())
                .put(key, System.currentTimeMillis() + durationMillis);
    }

    public void removeCooldown(UUID playerId, String key) {
        Map<String, Long> playerCooldowns = cooldowns.get(playerId);
        if (playerCooldowns != null) {
            playerCooldowns.remove(key);
        }
    }
}