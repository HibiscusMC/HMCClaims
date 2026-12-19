package com.hibiscusmc.hmcclaims.claim;

import java.util.UUID;

/**
 * A claim of another owner that a region is closer to than the required distance.
 */
public record NearbyClaim(UUID claimId, UUID owner, String name, int requiredDistance) {
}
