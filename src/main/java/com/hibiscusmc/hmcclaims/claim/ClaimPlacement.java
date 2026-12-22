package com.hibiscusmc.hmcclaims.claim;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

/**
 * A claim a player wants to create or resize.
 *
 * @param main          the parent claim of a sub claim, {@code null} for a main claim.
 * @param resizingClaim the claim being resized, {@code null} to create a new one.
 */
public record ClaimPlacement(@NotNull ClaimRegion region, @Nullable Claim main, @Nullable Claim resizingClaim) {
}