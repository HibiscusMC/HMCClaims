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

import java.util.List;
import java.util.Map;

@Singleton
public class ClaimInspector {

    @Inject
    private ClaimManager claimManager;

    @Inject
    private BlockMarker marker;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * Tells the player who owns the claims at the location and marks their corners.
     *
     * @return {@code false} if there is no claim there.
     */
    public boolean inspectClaimsAt(@NotNull Player player, @NotNull Location location, long markerMillis) {
        List<Claim> claims = claimManager.getClaimsAt(location);
        if (claims.isEmpty()) {
            return false;
        }

        Messages messages = messagesHolder.get();

        for (Claim claim : claims) {
            if (claims.size() == 1 || claim.main() != null) {
                String ownerName = claimManager.resolveOwnerName(claim.claimId(), claim.owner());

                text.send(player, messages.claims().ownedBy(), Map.of(
                        "name", claim.name(),
                        "owner", ownerName
                ));
            }

            if (claim.owner().equals(player.getUniqueId())) {
                marker.mark(player, claim.region().getLCornerBlocks(), claim.main() != null ? MarkType.INSPECT_SUB : MarkType.INSPECT, markerMillis);
            } else {
                marker.mark(player, claim.region().getLCornerBlocks(), claim.main() != null ? MarkType.INSPECT_SUB_OTHER : MarkType.INSPECT_OTHER, markerMillis);
            }
        }

        return true;
    }
}