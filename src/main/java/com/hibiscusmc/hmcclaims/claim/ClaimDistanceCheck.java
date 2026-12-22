package com.hibiscusmc.hmcclaims.claim;

import java.util.List;

/**
 * The outcome of checking a resize against the minimum distance between claims.
 *
 * @param refused         claims the resize gets too close to, or closer than before, so their owners have to approve it.
 * @param tolerated       neighbours the claim was already too close to and doesn't get any closer to.
 */
public record ClaimDistanceCheck(List<NearbyClaim> refused, List<NearbyClaim> tolerated) {
}
