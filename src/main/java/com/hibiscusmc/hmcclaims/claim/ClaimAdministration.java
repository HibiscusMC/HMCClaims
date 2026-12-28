package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.storage.StorageHolder;
import com.hibiscusmc.hmcclaims.user.PlayerResolver;
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.ChatPages;
import com.hibiscusmc.hmcclaims.util.Logger;
import com.hibiscusmc.hmcclaims.util.PlaceholderUtil;
import com.hibiscusmc.hmcclaims.util.SchedulerUtil;
import com.hibiscusmc.hmcclaims.util.StringUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.kyori.adventure.text.event.HoverEvent;
import net.minecraft.server.players.NameAndId;
import org.bukkit.Bukkit;
import org.bukkit.HeightMap;
import org.bukkit.Location;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

/**
 * Staff actions on other players' claims. Main thread only.
 */
@Singleton
public class ClaimAdministration {

    private static final String ALL_CLAIMS = "all";

    @Inject
    private ClaimManager claimManager;

    @Inject
    private ClaimLoader claimLoader;

    @Inject
    private ClaimTransfers claimTransfers;

    @Inject
    private PlayerResolver playerResolver;

    @Inject
    private UserManager userManager;

    @Inject
    private StorageHolder storageHolder;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private PlaceholderUtil placeholders;

    @Inject
    private UnloadedClaims unloadedClaims;

    @Inject
    private ChatPages chatPages;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    private record InactiveOwner(UUID owner, String name, Instant lastOnline, int claimCount) {
    }

    public void listClaims(@NotNull CommandSender sender, @NotNull String playerName, int page) {
        resolveTarget(sender, playerName, target -> sendClaimList(sender, target, page));
    }

    /**
     * Shows the claim with the id, or the one the sender is standing in when the id is {@code null}.
     */
    public void showClaimDetails(@NotNull CommandSender sender, @Nullable String claimId) {
        Claim claim = requireClaim(sender, claimId);
        if (claim == null) {
            return;
        }

        UUID owner = claim.owner();
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();

        if (Bukkit.getPlayer(owner) != null) {
            sendClaimDetails(sender, claim, messages.ownerOnline());
            return;
        }

        User cached = userManager.getUser(owner).orElse(null);
        CompletableFuture<User> lookup = cached != null
                ? CompletableFuture.completedFuture(cached)
                : storageHolder.get().users().getUser(owner);

        lookup.whenComplete((user, failure) -> scheduler.schedule(() -> {
            if (failure != null) {
                Logger.error("Couldn't look up the owner of claim " + claim.claimId(), failure);
            }

            Instant lastOnline = user == null ? null : user.lastOnline();

            sendClaimDetails(sender, claim, lastOnline == null ? messages.ownerUnknown() : StringUtil.formatDate(lastOnline));
        }));
    }

    /**
     * Teleports the sender to the player's claim. Without an id, a player with several claims gets listed instead.
     */
    public void teleportToClaim(@NotNull Player sender, @NotNull String playerName, @Nullable String claimId) {
        resolveTarget(sender, playerName, target -> {
            if (claimId != null) {
                Claim claim = requireClaim(sender, claimId);

                if (claim != null) {
                    teleportToCentre(sender, claim);
                }

                return;
            }

            List<Claim> claims = loadMainClaims(target.id());

            if (claims.size() == 1) {
                teleportToCentre(sender, claims.getFirst());
                return;
            }

            sendClaimList(sender, target, 1);
        });
    }

    /**
     * Deletes one of the player's claims, or all of them, once confirmed.
     */
    public void deleteClaims(@NotNull CommandSender sender, @NotNull String playerName, @NotNull String claimId, boolean confirmed) {
        resolveTarget(sender, playerName, target -> {
            if (claimId.equalsIgnoreCase(ALL_CLAIMS)) {
                deleteAllClaims(sender, target, confirmed);
                return;
            }

            deleteSingleClaim(sender, target, claimId, confirmed);
        });
    }

    /**
     * Makes the player the owner of the main claim, ignoring their claim block balance.
     */
    public void transferClaim(@NotNull CommandSender sender, @NotNull String recipientName, @Nullable String claimId) {
        Claim found = requireClaim(sender, claimId);
        if (found == null) {
            return;
        }

        Claim claim = found.main() != null ? found.main() : found;

        resolveTarget(sender, recipientName, target -> {
            if (claim.owner().equals(target.id())) {
                text.send(sender, messagesHolder.get().claims().memberAlreadyOwner());
                return;
            }

            userManager.getOrLoadUser(target.id(), target.name())
                    .whenComplete((recipient, failure) -> scheduler.schedule(() -> {
                        if (failure != null) {
                            sendLookupFailure(sender, target.name(), failure);
                            return;
                        }

                        completeTransfer(sender, claim, target, recipient);
                    }));
        });
    }

    /**
     * Lists the owners of main claims who are offline and haven't been online for more than the days, oldest first.
     * Claims are counted without loading them.
     */
    public void listInactiveOwners(@NotNull CommandSender sender, int days, int page) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();

        if (days < 1) {
            text.send(sender, messages.invalidDays());
            return;
        }

        Instant now = Instant.now();
        Instant cutoff = days >= ChronoUnit.DAYS.between(Instant.EPOCH, now)
                ? Instant.EPOCH
                : now.minus(days, ChronoUnit.DAYS);

        storageHolder.get().users().getUsersLastOnlineBefore(cutoff)
                .whenComplete((users, failure) -> scheduler.schedule(() -> {
                    if (failure != null) {
                        Logger.error("Couldn't look up the inactive players", failure);
                        text.send(sender, messages.inactiveLookupFailed());
                        return;
                    }

                    sendInactiveList(sender, findInactiveOwners(users, cutoff), days, page);
                }));
    }

    private List<InactiveOwner> findInactiveOwners(List<User> storedUsers, Instant cutoff) {
        Map<UUID, User> stored = new HashMap<>();

        for (User user : storedUsers) {
            stored.put(user.uuid(), user);
        }

        List<InactiveOwner> inactive = new ArrayList<>();

        for (Map.Entry<UUID, Integer> owned : countMainClaims().entrySet()) {
            UUID owner = owned.getKey();

            if (Bukkit.getPlayer(owner) != null) {
                continue;
            }

            User user = userManager.getUser(owner).orElse(stored.get(owner));

            if (user == null || user.lastOnline() == null || !user.lastOnline().isBefore(cutoff)) {
                continue;
            }

            inactive.add(new InactiveOwner(owner, user.lastKnownName(), user.lastOnline(), owned.getValue()));
        }

        inactive.sort(Comparator.comparing(InactiveOwner::lastOnline).thenComparing(InactiveOwner::owner));

        return inactive;
    }

    private Map<UUID, Integer> countMainClaims() {
        Map<UUID, Integer> counts = new HashMap<>();

        for (Claim claim : claimManager.claims().values()) {
            if (claim.main() == null) {
                counts.merge(claim.owner(), 1, Integer::sum);
            }
        }

        for (Set<RawClaim> raws : unloadedClaims.players().values()) {
            for (RawClaim raw : raws) {
                if (raw.parentId() == null && claimManager.getClaim(raw.claimId()).isEmpty()) {
                    counts.merge(raw.owner(), 1, Integer::sum);
                }
            }
        }

        return counts;
    }

    private void sendInactiveList(CommandSender sender, List<InactiveOwner> owners, int days, int requestedPage) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();

        if (owners.isEmpty()) {
            text.send(sender, messages.noInactiveOwners(), Map.of("days", days + ""));
            return;
        }

        ChatPages.Page<InactiveOwner> page = chatPages.slicePage(owners, requestedPage);

        text.send(sender, messages.inactiveHeader(), Map.of(
                "days", days + "",
                "amount", owners.size() + "",
                "page", page.number() + "",
                "pages", page.total() + ""
        ));

        for (InactiveOwner owner : page.entries()) {
            sender.sendMessage(text.parseWithPrefix(messages.inactiveEntry(), sender, Map.<String, Object>of(
                    "name", owner.name(),
                    "last_online", StringUtil.formatDate(owner.lastOnline()),
                    "amount", owner.claimCount() + "",
                    "claims", chatPages.buildCommandButton(sender, messages.claimsButton(), "/hmcclaims list " + owner.name())
            )));
        }

        chatPages.sendPageButtons(sender, "/hmcclaims inactive " + days, page);
    }

    private void completeTransfer(CommandSender sender, Claim claim, NameAndId target, User recipient) {
        Messages messages = messagesHolder.get();

        if (claimManager.getClaim(claim.claimId()).orElse(null) != claim) {
            text.send(sender, messages.commands().admin().claimNotFound());
            return;
        }

        if (claim.owner().equals(target.id())) {
            text.send(sender, messages.claims().memberAlreadyOwner());
            return;
        }

        claimTransfers.transferOwnership(claim, target, recipient);

        text.send(sender, messages.claims().claimTransferred(), Map.of(
                "name", target.name(),
                "player_head", "<head:" + target.name() + ">",
                "claim", claim.name()
        ));
    }

    private void resolveTarget(CommandSender sender, String playerName, Consumer<NameAndId> action) {
        playerResolver.resolve(playerName)
                .whenComplete((target, failure) -> scheduler.schedule(() -> {
                    if (failure != null) {
                        sendLookupFailure(sender, playerName, failure);
                        return;
                    }

                    if (target == null) {
                        text.send(sender, messagesHolder.get().commands().playerNotFound());
                        return;
                    }

                    action.accept(target);
                }));
    }

    private void sendLookupFailure(CommandSender sender, String playerName, Throwable failure) {
        Logger.error("Couldn't look up the player " + playerName, failure);

        text.send(sender, messagesHolder.get().commands().admin().lookupFailed(), Map.of("name", playerName));
    }

    private @Nullable Claim requireClaim(CommandSender sender, @Nullable String claimId) {
        Messages messages = messagesHolder.get();

        if (claimId != null) {
            Claim claim = claimLoader.findClaim(claimId).orElse(null);

            if (claim == null) {
                text.send(sender, messages.commands().admin().claimNotFound());
            }

            return claim;
        }

        if (!(sender instanceof Player player)) {
            text.send(sender, messages.commands().admin().mustSpecifyClaim());
            return null;
        }

        Claim claim = claimManager.getClaimAt(player.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
        }

        return claim;
    }

    private List<Claim> loadMainClaims(UUID owner) {
        return claimLoader.loadPlayerClaims(owner).stream()
                .filter(claim -> claim.main() == null)
                .sorted(Comparator.comparing(Claim::claimedTimestamp).thenComparing(Claim::claimId))
                .toList();
    }

    private void sendClaimList(CommandSender sender, NameAndId target, int requestedPage) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();
        List<Claim> claims = loadMainClaims(target.id());

        if (claims.isEmpty()) {
            text.send(sender, messages.noClaims(), Map.of("name", target.name()));
            return;
        }

        ChatPages.Page<Claim> page = chatPages.slicePage(claims, requestedPage);

        text.send(sender, messages.listHeader(), Map.of(
                "name", target.name(),
                "amount", claims.size() + "",
                "page", page.number() + "",
                "pages", page.total() + ""
        ));

        for (Claim claim : page.entries()) {
            sendClaimListEntry(sender, target, claim);
        }

        chatPages.sendPageButtons(sender, "/hmcclaims list " + target.name(), page);
    }

    private void sendClaimListEntry(CommandSender sender, NameAndId target, Claim claim) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();
        ClaimRegion region = claim.region();
        String claimId = claim.claimId().toString();

        Map<String, Object> data = new HashMap<>(placeholders.claimInfo(claim));
        data.put("x", Math.floorDiv(region.minX() + region.maxX(), 2) + "");
        data.put("z", Math.floorDiv(region.minZ() + region.maxZ(), 2) + "");
        data.put("info", chatPages.buildCommandButton(sender, messages.infoButton(), "/hmcclaims info " + claimId));
        data.put("tp", sender.hasPermission("hmcclaims.commands.admin.tp")
                ? chatPages.buildCommandButton(sender, messages.teleportButton(), "/hmcclaims tp " + target.name() + " " + claimId)
                : Component.empty());

        sender.sendMessage(text.parseWithPrefix(messages.listEntry(), sender, data));
    }

    private void sendClaimDetails(CommandSender sender, Claim claim, String lastOnline) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();
        ClaimRegion region = claim.region();
        String claimId = claim.claimId().toString();

        Component id = Component.text(claimId)
                .clickEvent(ClickEvent.copyToClipboard(claimId))
                .hoverEvent(HoverEvent.showText(text.parseWithPrefix(messages.copyTooltip(), sender, false)));

        Map<String, Object> data = new HashMap<>(placeholders.claimInfo(claim));
        data.put("claim_id", id);
        data.put("owner", claimManager.resolveOwnerName(claim.claimId(), claim.owner()));
        data.put("last_online", lastOnline);
        data.put("min_x", region.minX() + "");
        data.put("min_z", region.minZ() + "");
        data.put("max_x", region.maxX() + "");
        data.put("max_z", region.maxZ() + "");
        data.put("banned_count", claim.bannedMembers().size() + "");

        sender.sendMessage(text.parseWithPrefix(messages.details(), sender, data));
    }

    private void teleportToCentre(Player sender, Claim claim) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();
        ClaimRegion region = claim.region();
        World world = region.bukkitWorld();

        if (world == null) {
            text.send(sender, messages.worldNotLoaded(), Map.of("world", region.worldName()));
            return;
        }

        int x = Math.floorDiv(region.minX() + region.maxX(), 2);
        int z = Math.floorDiv(region.minZ() + region.maxZ(), 2);
        String name = claim.name();

        world.getChunkAtAsync(x >> 4, z >> 4)
                .whenComplete((chunk, failure) -> scheduler.schedule(() -> {
                    if (failure != null) {
                        Logger.error("Couldn't load the chunk to teleport to claim " + claim.claimId(), failure);
                        text.send(sender, messages.teleportFailed());
                        return;
                    }

                    if (!sender.isOnline()) {
                        return;
                    }

                    Location current = sender.getLocation();
                    Location destination = new Location(world, x + 0.5, findSafeHeight(world, x, z), z + 0.5, current.getYaw(), current.getPitch());

                    sender.teleportAsync(destination)
                            .whenComplete((teleported, error) -> scheduler.schedule(() -> {
                                if (error != null || !teleported) {
                                    text.send(sender, messages.teleportFailed());
                                    return;
                                }

                                text.send(sender, messages.teleported(), Map.of("claim", name));
                            }));
                }));
    }

    private int findSafeHeight(World world, int x, int z) {
        int highest = world.getHighestBlockYAt(x, z, HeightMap.MOTION_BLOCKING) + 1;

        if (world.getEnvironment() != World.Environment.NETHER) {
            return highest;
        }

        int roof = world.getMinHeight() + world.getLogicalHeight() - 1;

        for (int y = roof - 2; y > world.getMinHeight(); y--) {
            if (world.getBlockAt(x, y - 1, z).isSolid()
                    && isStandingSpace(world.getBlockAt(x, y, z))
                    && isStandingSpace(world.getBlockAt(x, y + 1, z))) {
                return y;
            }
        }

        return highest;
    }

    private boolean isStandingSpace(Block block) {
        return block.isPassable() && !block.isLiquid();
    }

    private void deleteSingleClaim(CommandSender sender, NameAndId target, String claimId, boolean confirmed) {
        Claim claim = requireClaim(sender, claimId);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (!claim.owner().equals(target.id())) {
            text.send(sender, messages.commands().admin().claimNotOwned(), Map.of("name", target.name()));
            return;
        }

        if (!confirmed) {
            sendDeletePrompt(sender, messages.commands().admin().deletePrompt(), "/hmcclaims delete " + target.name() + " " + claim.claimId() + " --confirm", Map.of(
                    "name", target.name(),
                    "claim", claim.name()
            ));
            return;
        }

        String name = claim.name();

        claimManager.deleteClaim(claim);
        userManager.getUser(target.id()).ifPresent(userManager::calculateUsedBlocks);

        text.send(sender, messages.claims().deleted(), Map.of("claim_name", name));
    }

    private void deleteAllClaims(CommandSender sender, NameAndId target, boolean confirmed) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();
        List<Claim> claims = loadMainClaims(target.id());

        if (claims.isEmpty()) {
            text.send(sender, messages.noClaims(), Map.of("name", target.name()));
            return;
        }

        Map<String, String> data = Map.of(
                "name", target.name(),
                "amount", claims.size() + ""
        );

        if (!confirmed) {
            sendDeletePrompt(sender, messages.deleteAllPrompt(), "/hmcclaims delete " + target.name() + " " + ALL_CLAIMS + " --confirm", data);
            return;
        }

        for (Claim claim : claims) {
            claimManager.deleteClaim(claim);
        }

        userManager.getUser(target.id()).ifPresent(userManager::calculateUsedBlocks);

        text.send(sender, messages.allDeleted(), data);
    }

    private void sendDeletePrompt(CommandSender sender, String template, String command, Map<String, String> placeholderData) {
        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();

        Map<String, Object> data = new HashMap<>(placeholderData);
        data.put("confirm", chatPages.buildCommandButton(sender, messages.confirmButton(), command));
        data.put("command", Component.text(command));

        sender.sendMessage(text.parseWithPrefix(template, sender, data));
    }
}