package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import net.minecraft.server.players.NameAndId;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Map;
import java.util.Objects;
import java.util.UUID;

/**
 * Changes an owner's allow list on behalf of a player and tells those involved. Only call it from the main thread.
 */
@Singleton
public class NeighbourPermits {

    @Inject
    private NeighbourAllowlist neighbourAllowlist;

    @Inject
    private ClaimApprovals approvals;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * Also approves the target's request if it's waiting for the owner.
     *
     * @return {@code false} if the target is the owner or was already allowed.
     */
    public boolean allowPlayer(@NotNull Player actor, @NotNull UUID owner, @NotNull NameAndId target) {
        Messages.Claims.Approval approval = messagesHolder.get().claims().approval();

        if (target.id().equals(owner)) {
            text.send(actor, approval.cantAllowSelf());
            return false;
        }

        if (!neighbourAllowlist.allowNeighbour(owner, target)) {
            text.send(actor, approval.alreadyAllowed(), Map.of("player", target.name()));
            return false;
        }

        text.send(actor, approval.allowed(), Map.of("player", target.name()));

        Player targetPlayer = Bukkit.getPlayer(target.id());
        if (targetPlayer == null) {
            return true;
        }

        text.send(targetPlayer, approval.allowedByOwner(), Map.of("player", resolveOwnerName(actor, owner)));

        Player ownerPlayer = Bukkit.getPlayer(owner);
        if (ownerPlayer != null && approvals.isAwaitingApproval(owner, target.id())) {
            approvals.approveRequest(ownerPlayer, targetPlayer);
        }

        return true;
    }

    /**
     * @return {@code false} if the player wasn't on the list.
     */
    public boolean disallowPlayer(@NotNull Player actor, @NotNull AllowedNeighbour neighbour) {
        Messages.Claims.Approval approval = messagesHolder.get().claims().approval();

        if (!neighbourAllowlist.disallowNeighbour(neighbour.owner(), neighbour.playerId())) {
            text.send(actor, approval.notAllowed());
            return false;
        }

        text.send(actor, approval.disallowed(), Map.of("player", neighbour.playerName()));

        return true;
    }

    private String resolveOwnerName(Player actor, UUID owner) {
        if (actor.getUniqueId().equals(owner)) {
            return actor.getName();
        }

        return Objects.requireNonNullElse(Bukkit.getOfflinePlayer(owner).getName(), actor.getName());
    }
}