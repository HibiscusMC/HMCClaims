package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.marker.BlockMarker;
import com.hibiscusmc.hmcclaims.marker.MarkType;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.Location;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Singleton
public class NearbyClaimInspector {
    private static final int LISTED_CLAIMS_LIMIT = 10;

    private static final int SPOT_RADIUS = 2;

    private static final List<String> COMPASS_DIRECTIONS = List.of(
            "north", "north-east", "east", "south-east", "south", "south-west", "west", "north-west"
    );

    @Inject
    private ClaimManager claimManager;

    @Inject
    private BlockMarker marker;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * Lists the claims of other owners that would have to approve a claim at the location. Inside one of the
     * player's own claims, the whole main claim is measured.
     */
    public void showNearbyClaims(@NotNull Player player, @NotNull Location location) {
        Claim ownClaim = claimManager.getClaimAt(location)
                .map(claim -> claim.main() != null ? claim.main() : claim)
                .filter(claim -> claim.owner().equals(player.getUniqueId()))
                .orElse(null);

        ClaimRegion region = ownClaim != null ? ownClaim.region() : createSpotRegion(location);

        List<NearbyClaim> nearbyClaims = claimManager.findTooCloseClaims(region, player.getUniqueId(), ownClaim).stream()
                .sorted(Comparator.comparingInt(NearbyClaim::distance))
                .toList();

        Messages.Claims.Inspecting messages = messagesHolder.get().claims().inspecting();

        if (nearbyClaims.isEmpty()) {
            text.send(player, messages.noNearbyClaims());
            return;
        }

        text.send(player, messages.nearbyHeader(), Map.of("amount", nearbyClaims.size() + ""));

        for (NearbyClaim nearby : nearbyClaims.stream().limit(LISTED_CLAIMS_LIMIT).toList()) {
            text.send(player, messages.nearbyEntry(), Map.of(
                    "name", nearby.name(),
                    "owner", claimManager.resolveOwnerName(nearby.claimId(), nearby.owner()),
                    "distance", nearby.distance() + "",
                    "direction", describeDirection(player.getLocation(), nearby.region())
            ));

            marker.mark(player, nearby.region().getLCornerBlocks(), MarkType.INSPECT_OTHER, TimeUnit.SECONDS.toMillis(10));
        }

        if (nearbyClaims.size() > LISTED_CLAIMS_LIMIT) {
            text.send(player, messages.nearbyMore(), Map.of("amount", nearbyClaims.size() - LISTED_CLAIMS_LIMIT + ""));
        }
    }

    private ClaimRegion createSpotRegion(Location location) {
        int x = location.getBlockX();
        int z = location.getBlockZ();

        return new ClaimRegion(location.getWorld().getName(), x - SPOT_RADIUS, x + SPOT_RADIUS, z - SPOT_RADIUS, z + SPOT_RADIUS);
    }

    private String describeDirection(Location from, ClaimRegion region) {
        int offsetX = Math.clamp(from.getBlockX(), region.minX(), region.maxX()) - from.getBlockX();
        int offsetZ = Math.clamp(from.getBlockZ(), region.minZ(), region.maxZ()) - from.getBlockZ();

        String direction = "here";

        if (offsetX != 0 || offsetZ != 0) {
            double angle = Math.toDegrees(Math.atan2(offsetX, -offsetZ));
            int sector = Math.floorMod((int) Math.round(angle / 45), COMPASS_DIRECTIONS.size());

            direction = COMPASS_DIRECTIONS.get(sector);
        }

        return messagesHolder.get().claims().inspecting().directions().getOrDefault(direction, direction);
    }
}