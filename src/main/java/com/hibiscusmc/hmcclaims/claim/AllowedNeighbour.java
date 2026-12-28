package com.hibiscusmc.hmcclaims.claim;

import org.jetbrains.annotations.NotNull;

import java.util.UUID;

/**
 * A player the owner lets claim near their claims without approval. The name is the one known when they were allowed.
 */
public record AllowedNeighbour(@NotNull UUID owner, @NotNull UUID playerId, @NotNull String playerName) {
}