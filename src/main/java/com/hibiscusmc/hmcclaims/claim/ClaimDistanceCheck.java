package com.hibiscusmc.hmcclaims.claim;

import java.util.List;

/**
 * The outcome of checking a resize against the minimum distance between claims.
 *
 * @param refusedDistance the largest required distance among new conflicts, {@code 0} if the resize is allowed.
 * @param tolerated       neighbours the claim was already too close to before the resize.
 */
public record ClaimDistanceCheck(int refusedDistance, List<NearbyClaim> tolerated) {
}
