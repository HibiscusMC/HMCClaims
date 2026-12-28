package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.storage.StorageHolder;
import net.minecraft.server.players.NameAndId;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Keeps the players each owner lets claim near their claims without approval.
 */
@Singleton
public class NeighbourAllowlist {

    private final Map<UUID, Map<UUID, AllowedNeighbour>> allowedByOwner
            = new ConcurrentHashMap<>();

    @Inject
    private StorageHolder storageHolder;

    /**
     * Replaces the cached lists with the stored ones. Blocks, call on startup.
     */
    public void loadAllowedNeighbours() {
        List<AllowedNeighbour> neighbours = storageHolder.get().neighbours()
                .getAllowedNeighbours()
                .join();

        allowedByOwner.clear();

        for (AllowedNeighbour neighbour : neighbours) {
            allowedByOwner.computeIfAbsent(neighbour.owner(), owner -> new ConcurrentHashMap<>())
                    .put(neighbour.playerId(), neighbour);
        }
    }

    public boolean isAllowedNear(@NotNull UUID owner, @NotNull UUID playerId) {
        return allowedByOwner.getOrDefault(owner, Map.of()).containsKey(playerId);
    }

    /**
     * Returns {@code false} if the player was already allowed.
     */
    public boolean allowNeighbour(@NotNull UUID owner, @NotNull NameAndId player) {
        AllowedNeighbour neighbour = new AllowedNeighbour(owner, player.id(), player.name());

        AllowedNeighbour previous = allowedByOwner.computeIfAbsent(owner, id -> new ConcurrentHashMap<>())
                .putIfAbsent(player.id(), neighbour);
        if (previous != null) {
            return false;
        }

        storageHolder.get().neighbours()
                .saveAllowedNeighbour(neighbour);

        return true;
    }

    /**
     * Returns {@code false} if the player wasn't on the list.
     */
    public boolean disallowNeighbour(@NotNull UUID owner, @NotNull UUID playerId) {
        Map<UUID, AllowedNeighbour> neighbours = allowedByOwner.get(owner);
        if (neighbours == null || neighbours.remove(playerId) == null) {
            return false;
        }

        storageHolder.get().neighbours()
                .deleteAllowedNeighbour(owner, playerId);

        return true;
    }

    /**
     * A copy of the owner's list, sorted by name ignoring case.
     */
    public @NotNull List<AllowedNeighbour> listAllowedNeighbours(@NotNull UUID owner) {
        return allowedByOwner.getOrDefault(owner, Map.of()).values().stream()
                .sorted(Comparator.comparing(AllowedNeighbour::playerName, String.CASE_INSENSITIVE_ORDER))
                .toList();
    }
}