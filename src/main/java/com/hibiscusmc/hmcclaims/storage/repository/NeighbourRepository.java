package com.hibiscusmc.hmcclaims.storage.repository;

import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import org.jetbrains.annotations.NotNull;

import java.util.List;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

/**
 * Handles asynchronous persistence and retrieval of {@link AllowedNeighbour} data.
 */
public interface NeighbourRepository {

    /**
     * Retrieves the allowed neighbours of every owner.
     */
    @NotNull
    CompletableFuture<@NotNull List<AllowedNeighbour>> getAllowedNeighbours();

    /**
     * Persists an allowed neighbour, updating the name if it's already stored.
     */
    @NotNull
    CompletableFuture<Void> saveAllowedNeighbour(@NotNull AllowedNeighbour neighbour);

    /**
     * Deletes a player from an owner's allowed neighbours.
     */
    @NotNull
    CompletableFuture<Void> deleteAllowedNeighbour(@NotNull UUID owner, @NotNull UUID playerId);
}