package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.config.Settings;
import com.hibiscusmc.hmcclaims.util.ChatPages;
import com.hibiscusmc.hmcclaims.util.SchedulerUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

/**
 * Lists the claims a player is a member of without owning them, loaded or not.
 */
@Singleton
public class TrustedClaims {

    @Inject
    private ClaimManager claimManager;

    @Inject
    private UnloadedClaims unloadedClaims;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private ChatPages chatPages;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private ConfigHolder<Settings> settingsHolder;

    @Inject
    private TextUtil text;

    private record Entry(UUID claimId, @Nullable UUID mainId, UUID owner, String name, String worldName,
                         int centreX, int centreZ) {
    }

    /**
     * Sends the page to the player. Unloaded claims are scanned off the main thread, so the list arrives later.
     */
    public void sendTrustedClaims(@NotNull Player player, int page) {
        UUID playerId = player.getUniqueId();
        List<Entry> loaded = snapshotLoadedEntries(playerId);
        List<RawClaim> unloaded = snapshotUnloadedClaims();

        scheduler.scheduleAsync(() -> {
            List<Entry> entries = mergeTrustedEntries(playerId, loaded, unloaded);

            scheduler.schedule(() -> sendEntryPage(player, entries, page));
        });
    }

    private List<Entry> snapshotLoadedEntries(UUID playerId) {
        List<Entry> entries = new ArrayList<>();

        for (Claim claim : claimManager.claims().values()) {
            if (claim.owner().equals(playerId) || claim.getMember(playerId).map(ClaimMember::banned).orElse(true)) {
                continue;
            }

            ClaimRegion region = claim.region();
            UUID mainId = claim.main() == null ? null : claim.main().claimId();

            entries.add(new Entry(claim.claimId(), mainId, claim.owner(), claim.name(), region.worldName(),
                    Math.floorDiv(region.minX() + region.maxX(), 2), Math.floorDiv(region.minZ() + region.maxZ(), 2)));
        }

        return entries;
    }

    private List<RawClaim> snapshotUnloadedClaims() {
        List<RawClaim> raws = new ArrayList<>();

        for (Set<RawClaim> owned : unloadedClaims.players().values()) {
            for (RawClaim raw : owned) {
                addUnloadedClaim(raws, raw);

                for (RawClaim subClaim : raw.subClaims()) {
                    addUnloadedClaim(raws, subClaim);
                }
            }
        }

        return raws;
    }

    private void addUnloadedClaim(List<RawClaim> raws, RawClaim raw) {
        if (claimManager.getClaim(raw.claimId()).isEmpty()) {
            raws.add(raw);
        }
    }

    private List<Entry> mergeTrustedEntries(UUID playerId, List<Entry> loaded, List<RawClaim> unloaded) {
        Map<UUID, Entry> entries = new LinkedHashMap<>();

        for (Entry entry : loaded) {
            entries.put(entry.claimId(), entry);
        }

        for (RawClaim raw : unloaded) {
            if (raw.owner().equals(playerId) || !ClaimSerializer.hasActiveMember(raw.membersBytes(), playerId)) {
                continue;
            }

            entries.putIfAbsent(raw.claimId(), new Entry(raw.claimId(), raw.parentId(), raw.owner(), raw.name(), raw.worldName(),
                    Math.floorDiv(raw.minX() + raw.maxX(), 2), Math.floorDiv(raw.minZ() + raw.maxZ(), 2)));
        }

        return entries.values().stream()
                .filter(entry -> entry.mainId() == null || !entries.containsKey(entry.mainId()))
                .sorted(Comparator.comparing(Entry::name, String.CASE_INSENSITIVE_ORDER).thenComparing(Entry::claimId))
                .toList();
    }

    private void sendEntryPage(Player player, List<Entry> entries, int requestedPage) {
        if (!player.isOnline()) {
            return;
        }

        Messages.Commands.ClaimCommands messages = messagesHolder.get().commands().claim();

        if (entries.isEmpty()) {
            text.send(player, messages.noTrustedClaims());
            return;
        }

        ChatPages.Page<Entry> page = chatPages.slicePage(entries, requestedPage);

        text.send(player, messages.trustedHeader(), Map.of(
                "amount", entries.size() + "",
                "page", page.number() + "",
                "pages", page.total() + ""
        ));

        Map<String, String> worldAliases = settingsHolder.get().worldAliases();

        for (Entry entry : page.entries()) {
            text.send(player, messages.trustedEntry(), Map.of(
                    "name", entry.name(),
                    "owner", claimManager.resolveOwnerName(entry.claimId(), entry.owner()),
                    "world", worldAliases.getOrDefault(entry.worldName(), entry.worldName()),
                    "x", entry.centreX() + "",
                    "z", entry.centreZ() + ""
            ));
        }

        chatPages.sendPageButtons(player, "/claim trusted", page);
    }
}