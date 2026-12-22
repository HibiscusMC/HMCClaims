package com.hibiscusmc.hmcclaims.listener;

import com.hibiscusmc.hmcclaims.api.event.ClaimDeleteEvent;
import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.ClaimApprovals;
import com.hibiscusmc.hmcclaims.claim.ClaimManager;
import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.claim.ClaimPlacement;
import com.hibiscusmc.hmcclaims.claim.ClaimPlacer;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.config.Settings;
import com.hibiscusmc.hmcclaims.marker.BlockMarker;
import com.hibiscusmc.hmcclaims.marker.MarkType;
import com.hibiscusmc.hmcclaims.selection.DisabledWorlds;
import com.hibiscusmc.hmcclaims.selection.Selection;
import com.hibiscusmc.hmcclaims.selection.SelectionManager;
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.block.Block;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerChangedWorldEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerItemHeldEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.event.player.PlayerTeleportEvent;
import org.bukkit.event.player.PlayerToggleSneakEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;

import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Handles all player-driven interactions related to claim selection and inspection.
 */
public class PlayerSelectionListener implements Listener {

    @Inject
    private BlockMarker marker;

    @Inject
    private SelectionManager selectionManager;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private ClaimPlacer claimPlacer;

    @Inject
    private ClaimApprovals approvals;

    @Inject
    private UserManager userManager;

    @Inject
    private ConfigHolder<Settings> settingsHolder;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private DisabledWorlds disabledWorlds;

    @Inject
    private TextUtil text;

    /**
     * Entry point for claim interactions. Dispatches to inspection or selection
     * logic based on the player's held item and sneaking state.
     *
     * @param event The interaction event.
     */
    @EventHandler
    public void onPlayerInteract(PlayerInteractEvent event) {
        if (event.getHand() != EquipmentSlot.HAND) {
            return;
        }

        Action action = event.getAction();
        Player player = event.getPlayer();
        ItemStack itemInHand = event.getItem();

        Settings settings = settingsHolder.get();
        Messages messages = messagesHolder.get();

        if (action.isRightClick() && selectionManager.isInspectionTool(itemInHand) && !isValidTool(itemInHand)) {
            event.setCancelled(true);

            Block clicked = event.getClickedBlock();
            Location location = action == Action.RIGHT_CLICK_BLOCK && clicked != null
                    ? clicked.getLocation()
                    : player.getLocation();

            if (!inspectClaimsAt(player, location)) {
                text.send(player, messages.claims().notClaimed());
            }

            return;
        }

        if (action != Action.RIGHT_CLICK_BLOCK && action != Action.LEFT_CLICK_BLOCK) {
            return;
        }

        Block block = event.getClickedBlock();
        if (block == null) {
            return;
        }

        if (itemInHand == null || itemInHand.getType() == Material.AIR) {
            if (!player.isSneaking() || !settings.inspection().emptyHand()) {
                return;
            }

            inspectClaimsAt(player, block.getLocation());
            return;
        }

        if (!isValidTool(itemInHand)) {
            return;
        }

        if (disabledWorlds.isDisabled(player.getWorld().getName())) {
            if (settings.announceDisabledWorld()) {
                text.send(player, messages.claims().disabled());
                event.setCancelled(true);
            }

            return;
        }

        event.setCancelled(true);

        if (action.isRightClick()) {
            selectionManager.handleSelection(player, block);
            return;
        }

        User user = userManager.getUser(player.getUniqueId())
                .orElseThrow(() -> new IllegalStateException("User not loaded!"));

        if (!user.hasActiveSelection()) {
            text.send(player, messages.claims().selecting().mustSelectRegion());
            return;
        }

        Selection selection = user.currentSelection();

        if (selectionManager.isStale(player, selection)) {
            selectionManager.destroySelection(player);
            text.send(player, messages.claims().selecting().selectionRemoved());
            return;
        }

        if (selection.points().size() < 2) {
            text.send(player, messages.claims().selecting().mustSelectPoints());
            return;
        }

        claimPlacer.submitPlacement(player, new ClaimPlacement(selection.region(), selection.main(), selection.resizingClaim()));
    }

    /**
     * Clears active selections if the player switches away from the claiming tool.
     */
    @EventHandler
    public void onPlayerItemHeld(PlayerItemHeldEvent event) {
        Player player = event.getPlayer();

        ItemStack oldItem = player.getInventory().getItem(event.getPreviousSlot());
        ItemStack newItem = player.getInventory().getItem(event.getNewSlot());

        boolean holdsTool = isValidTool(newItem);
        if (holdsTool == isValidTool(oldItem)) {
            return;
        }

        if (holdsTool) {
            selectionManager.activatePendingResize(player);
            return;
        }

        removeSelection(player, false);
    }

    /**
     * Lets players leave resize mode by sneaking.
     */
    @EventHandler
    public void onPlayerSneak(PlayerToggleSneakEvent event) {
        if (!event.isSneaking()) {
            return;
        }

        Player player = event.getPlayer();

        Selection selection = selectionManager.currentResize(player);
        if (selection == null) {
            return;
        }

        selectionManager.cancelResize(player);
    }

    /**
     * Ensures visual markers and selections are cleared when a player
     * teleports away.
     */
    @EventHandler
    public void onPlayerTeleport(PlayerTeleportEvent event) {
        removeSelection(event.getPlayer(), true);
    }

    /**
     * Ensures visual markers and selections are cleared when a player
     * changes worlds.
     */
    @EventHandler
    public void onPlayerChangeWorld(PlayerChangedWorldEvent event) {
        removeSelection(event.getPlayer(), true);
    }

    /**
     * Final cleanup of user selection data upon disconnection to prevent memory leaks.
     */
    @EventHandler
    public void onPlayerDisconnect(PlayerQuitEvent event) {
        Player player = event.getPlayer();

        approvals.discardRequest(player.getUniqueId());
        selectionManager.destroySelection(player);
        marker.clearAllMarks(player.getUniqueId());
    }

    /**
     * Drops selections that refer to a claim that is being deleted.
     */
    @EventHandler(priority = EventPriority.MONITOR)
    public void onClaimDelete(ClaimDeleteEvent event) {
        Claim deleted = event.claim();

        for (Player player : Bukkit.getOnlinePlayers()) {
            User user = userManager.getUser(player.getUniqueId())
                    .orElse(null);

            if (user == null || !user.hasActiveSelection()) {
                continue;
            }

            Selection selection = user.currentSelection();
            Claim resizing = selection.resizingClaim();

            boolean affected = selection.main() == deleted
                    || resizing == deleted
                    || (resizing != null && resizing.main() == deleted);

            if (!affected) {
                continue;
            }

            selectionManager.destroySelection(player);
            text.send(player, messagesHolder.get().claims().selecting().selectionRemoved());
        }
    }

    /**
     * Checks if the item stack is a valid claiming tool
     */
    private boolean isValidTool(ItemStack tool) {
        return selectionManager.isClaimTool(tool);
    }

    /**
     * Utility method to reset a player's selection state and notify them.
     *
     * @param player The player to reset.
     * @param force  {@code true} if the action triggering the method requires the selection to
     *               be removed, {@code false} if it's a soft removal (like switching the held item).
     *               <br>A soft removal (passing a {@code false} value) won't remove the selection if the player
     *               is resizing the claim.
     */
    private void removeSelection(Player player, boolean force) {
        if (selectionManager.hasSelection(player)) {
            if (!force) {
                User user = userManager.getUser(player.getUniqueId())
                        .orElseThrow(() -> new IllegalStateException("User not loaded!"));

                Selection selection = user.currentSelection();
                if (selection == null) {
                    return;
                }

                if (selection.resizingClaim() != null) {
                    selectionManager.suspendResize(player, selection);
                    return;
                }
            }

            selectionManager.destroySelection(player);
            text.send(player, messagesHolder.get().claims().selecting().selectionRemoved());
        }
    }

    private boolean inspectClaimsAt(Player player, Location location) {
        List<Claim> claims = claimManager.getClaimsAt(location);
        if (claims.isEmpty()) {
            return false;
        }

        Messages messages = messagesHolder.get();

        for (Claim claim : claims) {
            if (claims.size() == 1 || claim.main() != null) {
                String ownerName = ownerName(claim);

                text.send(player, messages.claims().ownedBy(), Map.of(
                        "name", claim.name(),
                        "owner", ownerName
                ));
            }

            if (claim.owner().equals(player.getUniqueId())) {
                marker.mark(player, claim.region().getLCornerBlocks(), claim.main() != null ? MarkType.INSPECT_SUB : MarkType.INSPECT, TimeUnit.SECONDS.toMillis(5));
            } else {
                marker.mark(player, claim.region().getLCornerBlocks(), claim.main() != null ? MarkType.INSPECT_SUB_OTHER : MarkType.INSPECT_OTHER, TimeUnit.SECONDS.toMillis(5));
            }
        }

        return true;
    }

    private String ownerName(@NotNull Claim claim) {
        String stored = claim.getMember(claim.owner())
                .map(ClaimMember::lastKnownName)
                .orElse("");

        if (!stored.isEmpty()) {
            return stored;
        }

        String offlineName = Bukkit.getOfflinePlayer(claim.owner()).getName();

        return offlineName != null ? offlineName : "unknown";
    }
}
