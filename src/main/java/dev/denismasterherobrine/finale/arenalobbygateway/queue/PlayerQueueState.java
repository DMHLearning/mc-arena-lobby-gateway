package dev.denismasterherobrine.finale.arenalobbygateway.queue;

import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Thread-safe registry that tracks which players are currently queued
 * and which arena mode they are waiting for.
 */
public class PlayerQueueState {

    private final ConcurrentMap<UUID, String> queuedPlayers = new ConcurrentHashMap<>();

    public void enqueue(UUID playerId, String mode) {
        queuedPlayers.put(playerId, mode);
    }

    public void dequeue(UUID playerId) {
        queuedPlayers.remove(playerId);
    }

    public boolean isQueued(UUID playerId) {
        return queuedPlayers.containsKey(playerId);
    }

    public Optional<String> getMode(UUID playerId) {
        return Optional.ofNullable(queuedPlayers.get(playerId));
    }
}
