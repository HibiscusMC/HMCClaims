package com.hibiscusmc.hmcclaims.claim;

import java.util.UUID;

/**
 * A claim of another owner that a region is closer to than the required distance.
 *
 * @param distance the blocks between the region and the claim, {@code 0} if they touch.
 * @param region   the area of the nearby claim.
 */
public record NearbyClaim(UUID claimId, UUID owner, String name, int distance, int requiredDistance, ClaimRegion region) {
}
