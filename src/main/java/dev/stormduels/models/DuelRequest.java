package dev.stormduels.models;

import java.util.UUID;

public class DuelRequest {

    private final UUID sender;
    private final UUID target;
    private final String kitName;
    private final long expiresAt;

    public DuelRequest(UUID sender, UUID target, String kitName, int expireSeconds) {
        this.sender = sender;
        this.target = target;
        this.kitName = kitName;
        this.expiresAt = System.currentTimeMillis() + (expireSeconds * 1000L);
    }

    public boolean isExpired() {
        return System.currentTimeMillis() > expiresAt;
    }

    public UUID getSender() { return sender; }
    public UUID getTarget() { return target; }
    public String getKitName() { return kitName; }
}
