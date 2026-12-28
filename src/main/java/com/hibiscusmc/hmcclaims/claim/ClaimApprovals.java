package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.config.Settings;
import com.hibiscusmc.hmcclaims.util.SchedulerUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/**
 * Keeps the claims that wait for nearby owners to approve them. Only call it from the main thread.
 */
@Singleton
public class ClaimApprovals {

    private final Map<UUID, PendingApproval> pending
            = new HashMap<>();

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private ConfigHolder<Settings> settingsHolder;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private TextUtil text;

    private static final class PendingApproval {

        private final Set<UUID> askedOwners;
        private final Set<UUID> unansweredOwners;
        private final Consumer<Set<UUID>> onApproved;

        private PendingApproval(Set<UUID> askedOwners, Consumer<Set<UUID>> onApproved) {
            this.askedOwners = Set.copyOf(askedOwners);
            this.unansweredOwners = new HashSet<>(askedOwners);
            this.onApproved = onApproved;
        }
    }

    public boolean hasOfflineOwner(@NotNull List<NearbyClaim> claims) {
        return claims.stream().anyMatch(nearby -> Bukkit.getPlayer(nearby.owner()) == null);
    }

    /**
     * Asks every owner of the conflicting claims to approve. The requester is told why if nobody gets asked.
     *
     * @param onApproved receives the asked owners once all of them have approved.
     * @return {@code false} if the requester already waits for an approval or an owner is offline.
     */
    public boolean requestApproval(@NotNull Player requester, @NotNull List<NearbyClaim> conflicts, @NotNull Consumer<Set<UUID>> onApproved) {
        Messages messages = messagesHolder.get();
        Messages.Claims.Approval approval = messages.claims().approval();
        UUID requesterId = requester.getUniqueId();

        if (pending.containsKey(requesterId)) {
            text.send(requester, approval.alreadyPending());
            return false;
        }

        if (hasOfflineOwner(conflicts)) {
            int distance = conflicts.stream().mapToInt(NearbyClaim::requiredDistance).max().orElse(0);

            text.send(requester, messages.claims().selecting().claimTooCloseOffline(), Map.of("distance", distance + ""));
            return false;
        }

        Map<UUID, NearbyClaim> conflictByOwner = new LinkedHashMap<>();
        for (NearbyClaim nearby : conflicts) {
            conflictByOwner.putIfAbsent(nearby.owner(), nearby);
        }

        PendingApproval request = new PendingApproval(conflictByOwner.keySet(), onApproved);
        pending.put(requesterId, request);

        Component approve = TextUtil.parse(approval.approveButton())
                .clickEvent(ClickEvent.runCommand("/claim approve " + requester.getName()));
        Component deny = TextUtil.parse(approval.denyButton())
                .clickEvent(ClickEvent.runCommand("/claim deny " + requester.getName()));

        for (NearbyClaim nearby : conflictByOwner.values()) {
            Player owner = Bukkit.getPlayer(nearby.owner());

            text.send(owner, approval.request(), Map.of(
                    "player", requester.getName(),
                    "claim", nearby.name(),
                    "distance", nearby.requiredDistance() + "",
                    "approve", approve,
                    "deny", deny
            ));
        }

        int seconds = Math.max(1, settingsHolder.get().claiming().distance().approvalTimeout());

        text.send(requester, approval.requested(), Map.of("seconds", seconds + ""));
        scheduler.scheduleLater(() -> expireRequest(requesterId, request), seconds * 20L);

        return true;
    }

    /**
     * Whether the requester has a pending request that the owner hasn't answered.
     */
    public boolean isAwaitingApproval(@NotNull UUID owner, @NotNull UUID requester) {
        PendingApproval request = pending.get(requester);

        return request != null && request.unansweredOwners.contains(owner);
    }

    public void approveRequest(@NotNull Player owner, @NotNull Player requester) {
        PendingApproval request = findAwaitingRequest(owner, requester);
        if (request == null) {
            return;
        }

        request.unansweredOwners.remove(owner.getUniqueId());
        text.send(owner, messagesHolder.get().claims().approval().approved(), Map.of("player", requester.getName()));

        if (request.unansweredOwners.isEmpty()) {
            pending.remove(requester.getUniqueId());
            request.onApproved.accept(request.askedOwners);
        }
    }

    public void denyRequest(@NotNull Player owner, @NotNull Player requester) {
        if (findAwaitingRequest(owner, requester) == null) {
            return;
        }

        Messages.Claims.Approval approval = messagesHolder.get().claims().approval();
        pending.remove(requester.getUniqueId());

        text.send(owner, approval.denied(), Map.of("player", requester.getName()));
        text.send(requester, approval.requestDenied(), Map.of("player", owner.getName()));
    }

    public void discardRequest(@NotNull UUID requester) {
        pending.remove(requester);
    }

    @Nullable
    private PendingApproval findAwaitingRequest(Player owner, Player requester) {
        PendingApproval request = pending.get(requester.getUniqueId());

        if (request == null || !request.unansweredOwners.contains(owner.getUniqueId())) {
            text.send(owner, messagesHolder.get().claims().approval().notFound(), Map.of("player", requester.getName()));
            return null;
        }

        return request;
    }

    private void expireRequest(UUID requesterId, PendingApproval request) {
        if (!pending.remove(requesterId, request)) {
            return;
        }

        Player requester = Bukkit.getPlayer(requesterId);
        if (requester != null) {
            text.send(requester, messagesHolder.get().claims().approval().expired());
        }
    }
}