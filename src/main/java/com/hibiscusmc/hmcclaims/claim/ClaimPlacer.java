package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.api.event.ClaimCreateEvent;
import com.hibiscusmc.hmcclaims.api.event.PreClaimCreateEvent;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.marker.BlockMarker;
import com.hibiscusmc.hmcclaims.marker.MarkType;
import com.hibiscusmc.hmcclaims.selection.DisabledWorlds;
import com.hibiscusmc.hmcclaims.selection.Selection;
import com.hibiscusmc.hmcclaims.selection.SelectionManager;
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.EventUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

/**
 * Creates or resizes claims from a finished selection.
 */
@Singleton
public class ClaimPlacer {

    @Inject
    private ClaimManager claimManager;

    @Inject
    private ClaimApprovals approvals;

    @Inject
    private ClaimDistanceNotifier distanceNotifier;

    @Inject
    private UserManager userManager;

    @Inject
    private SelectionManager selectionManager;

    @Inject
    private BlockMarker marker;

    @Inject
    private DisabledWorlds disabledWorlds;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * Places the claim right away, or once the owners of the claims that are too close have approved it.
     */
    public void submitPlacement(@NotNull Player player, @NotNull ClaimPlacement placement) {
        placeClaim(player, placement, Set.of());
    }

    private void placeClaim(Player player, ClaimPlacement placement, Set<UUID> approvedOwners) {
        User user = userManager.getUser(player.getUniqueId()).orElse(null);
        if (user == null) {
            return;
        }

        Messages.Claims messages = messagesHolder.get().claims();
        ClaimRegion region = placement.region();
        Claim resizingClaim = placement.resizingClaim();
        boolean main = placement.main() == null;

        if (resizingClaim != null) {
            boolean leavesSubClaimOutside = resizingClaim.subClaims().stream()
                    .anyMatch(subClaim -> !region.enclosesRegion(subClaim.region()));
            if (leavesSubClaimOutside) {
                text.send(player, messages.resizing().subClaimsOutside());
                return;
            }

            if (resizingClaim.main() != null && !resizingClaim.main().region().enclosesRegion(region)) {
                text.send(player, messages.resizing().withinMainClaim());
                return;
            }
        }

        if (claimManager.isOverlapping(region, player.getUniqueId(), !main, resizingClaim)) {
            text.send(player, messages.selecting().claimOverlaps());
            return;
        }

        long diff = region.getSurfaceArea() - (resizingClaim == null ? 0 : resizingClaim.region().getSurfaceArea());
        List<NearbyClaim> tolerated = List.of();

        if (main) {
            long currentBlocks = userManager.getRemainingBlocks(user);

            if (diff > 0 && diff > currentBlocks) {
                text.send(player, messages.selecting().notEnoughClaimBlocks(), Map.of(
                        "required_blocks", diff + "",
                        "current_blocks", currentBlocks + ""
                ));

                return;
            }

            List<NearbyClaim> conflicts;

            if (resizingClaim == null) {
                conflicts = claimManager.findTooCloseClaims(region, player.getUniqueId(), null);
            } else {
                ClaimDistanceCheck check = claimManager.checkResizeDistance(region, player.getUniqueId(), resizingClaim);

                conflicts = check.refused();
                tolerated = check.tolerated();
            }

            List<NearbyClaim> unapproved = conflicts.stream()
                    .filter(nearby -> !approvedOwners.contains(nearby.owner()))
                    .toList();

            if (!unapproved.isEmpty()) {
                if (approvedOwners.isEmpty()) {
                    requestPlacementApproval(player, placement, unapproved);
                } else {
                    int distance = claimManager.largestRequiredDistance(unapproved);
                    text.send(player, messages.selecting().claimTooClose(), Map.of("distance", distance + ""));
                }

                return;
            }
        }

        Claim claim = createOrResizeClaim(player, user, placement);
        if (claim == null) {
            return;
        }

        if (approvedOwners.isEmpty()) {
            selectionManager.destroySelection(player);
        } else {
            destroyResizeSelection(player, resizingClaim);
        }

        if (!main) {
            text.send(player, resizingClaim == null ? messages.subCreated() : messages.subResized(), Map.of(
                    "name", claim.name()
            ));
        } else if (resizingClaim != null && diff < 0) {
            text.send(player, messages.shrunk(), Map.of(
                    "name", claim.name(),
                    "refund", -diff + ""
            ));
        } else {
            text.send(player, resizingClaim == null ? messages.created() : messages.resized(), Map.of(
                    "name", claim.name(),
                    "price", diff + ""
            ));
        }

        if (player.getWorld().getName().equals(claim.region().worldName())) {
            marker.mark(player, claim.region().getLCornerBlocks(), main ? MarkType.CREATE : MarkType.CREATE_SUB, TimeUnit.SECONDS.toMillis(10));
        }

        distanceNotifier.notifyTolerated(player, tolerated);
        userManager.calculateUsedBlocks(player.getUniqueId());
    }

    private void requestPlacementApproval(Player player, ClaimPlacement placement, List<NearbyClaim> conflicts) {
        Claim resizingClaim = placement.resizingClaim();
        ClaimRegion originalRegion = resizingClaim == null ? null : resizingClaim.region();

        boolean requested = approvals.requestApproval(player, conflicts,
                approvedOwners -> placeApprovedClaim(player, placement, originalRegion, approvedOwners));
        if (requested) {
            selectionManager.destroySelection(player);
        }
    }

    private void placeApprovedClaim(Player player, ClaimPlacement placement, @Nullable ClaimRegion originalRegion, Set<UUID> approvedOwners) {
        if (!player.isOnline()) {
            return;
        }

        Claim resizingClaim = placement.resizingClaim();
        boolean outdated = resizingClaim != null
                && (claimManager.getClaim(resizingClaim.claimId()).orElse(null) != resizingClaim
                || !resizingClaim.owner().equals(player.getUniqueId())
                || resizingClaim.region() != originalRegion);

        if (outdated || disabledWorlds.isDisabled(placement.region().worldName())) {
            text.send(player, messagesHolder.get().claims().approval().unavailable());
            return;
        }

        placeClaim(player, placement, approvedOwners);
    }

    @Nullable
    private Claim createOrResizeClaim(Player player, User user, ClaimPlacement placement) {
        Claim resizingClaim = placement.resizingClaim();

        if (resizingClaim != null) {
            return claimManager.resizeClaim(player, resizingClaim, placement.region()) ? resizingClaim : null;
        }

        PreClaimCreateEvent event = new PreClaimCreateEvent(player, placement.region(), placement.main());
        EventUtil.call(event);

        if (event.isCancelled()) {
            return null;
        }

        Claim claim = claimManager.createClaim(user, placement.region(), placement.main());
        EventUtil.call(new ClaimCreateEvent(player, claim));

        return claim;
    }

    private void destroyResizeSelection(Player player, @Nullable Claim resizedClaim) {
        Selection resizing = selectionManager.currentResize(player);

        if (resizing != null && resizing.resizingClaim() == resizedClaim) {
            selectionManager.destroySelection(player);
        }
    }
}