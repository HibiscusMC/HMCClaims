package com.hibiscusmc.hmcclaims.command;

import com.hibiscusmc.hmcclaims.api.event.ClaimAccessChangeEvent;
import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.ClaimAccess;
import com.hibiscusmc.hmcclaims.claim.ClaimApprovals;
import com.hibiscusmc.hmcclaims.claim.ClaimExpander;
import com.hibiscusmc.hmcclaims.claim.ClaimManager;
import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.claim.permission.Permission;
import com.hibiscusmc.hmcclaims.command.argument.Member;
import com.hibiscusmc.hmcclaims.command.argument.PlayerName;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.gui.GuiMetadata;
import com.hibiscusmc.hmcclaims.gui.impl.ClaimDeleteGui;
import com.hibiscusmc.hmcclaims.gui.impl.ClaimMemberListGui;
import com.hibiscusmc.hmcclaims.menu.MenuService;
import com.hibiscusmc.hmcclaims.selection.SelectionManager;
import com.hibiscusmc.hmcclaims.storage.Storage;
import com.hibiscusmc.hmcclaims.storage.StorageHolder;
import com.hibiscusmc.hmcclaims.user.PlayerResolver;
import com.hibiscusmc.hmcclaims.util.EventUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.entity.Player;
import team.hypox.command.core.annotation.Command;
import team.hypox.command.core.annotation.Sender;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;

import java.util.Map;

@Command(names = {"claim"}, permission = "hmcclaims.commands.claim")
public class ClaimCommand implements CommandClass {

    @Inject
    private ClaimAccess access;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private ClaimExpander expander;

    @Inject
    private ClaimApprovals approvals;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private StorageHolder storageHolder;

    @Inject
    private MenuService menus;

    @Inject
    private SelectionManager selectionManager;

    @Inject
    private PlayerResolver playerResolver;

    @Inject
    private TextUtil text;

    @Command
    public void root(@Sender Player sender) {
        info(sender);
    }

    @Command(names = {"info"})
    public void info(@Sender Player sender) {
        Messages messages = messagesHolder.get();

        Claim claim = claimManager.getClaimAt(sender.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
            return;
        }

        if (!access.canOpen(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        menus.open(ClaimMemberListGui.class, sender, new GuiMetadata(claim));
    }

    @Command(names = {"delete"})
    public void delete(@Sender Player sender) {
        Messages messages = messagesHolder.get();

        Claim claim = claimManager.getClaimAt(sender.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
            return;
        }

        if (!access.isOwner(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        menus.open(ClaimDeleteGui.class, sender, new GuiMetadata(claim));
    }

    @Command(names = {"expand"}, permission = "hmcclaims.commands.claim.expand")
    public void expand(@Sender Player sender, int amount) {
        Messages messages = messagesHolder.get();

        Claim claim = claimManager.getClaimAt(sender.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
            return;
        }

        if (!claim.owner().equals(sender.getUniqueId())) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        if (amount <= 0) {
            text.send(sender, messages.claims().expanding().invalidAmount());
            return;
        }

        expander.prompt(sender, claim, sender.getFacing(), amount);
    }

    @Command(names = {"approve"})
    public void approveNearbyClaim(@Sender Player sender, Player requester) {
        approvals.approveRequest(sender, requester);
    }

    @Command(names = {"deny"})
    public void denyNearbyClaim(@Sender Player sender, Player requester) {
        approvals.denyRequest(sender, requester);
    }

    @Command(names = {"add", "trust"})
    public void add(@Sender Player sender, @PlayerName String playerName) {
        Messages messages = messagesHolder.get();

        Claim claim = claimManager.getClaimAt(sender.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
            return;
        }

        if (!access.canOpen(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        if (!access.actor(sender, claim).map(member -> member.hasPermission(Permission.MANAGE_MEMBERS)).orElse(false)) {
            text.send(sender, messages.commands().noPermission());
            return;
        }

        playerResolver.resolve(playerName, player -> {
            if (player == null) {
                text.send(sender, messages.commands().playerNotFound());
                return;
            }

            ClaimMember added = claim.addMember(player);
            if (added == null) {
                text.send(sender, messages.claims().memberAlreadyAdded());
                return;
            }

            Storage storage = storageHolder.get();
            storage.claims()
                    .saveMembers(claim);

            EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.MEMBER_ADDED, added.uuid()));

            text.send(sender, messages.claims().memberAdded(), Map.of(
                    "player_head", "<head:" + player.name() + ">",
                    "name", player.name(),
                    "claim", claim.name()
            ));
        });
    }

    @Command(names = {"remove", "untrust"}, permission = "hmcclaims.commands.claim.remove")
    public void remove(@Sender Player sender, @Member ClaimMember member) {
        Messages messages = messagesHolder.get();

        Claim claim = claimManager.getClaimAt(sender.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
            return;
        }

        if (member.isOwner()) {
            text.send(sender, messages.claims().cantRemoveOwner());
            return;
        }

        if (!access.actor(sender, claim).map(actor -> actor.hasPermission(Permission.MANAGE_MEMBERS) && actor.canManage(member)).orElse(false)) {
            text.send(sender, messages.commands().noPermission());
            return;
        }

        String playerName = member.lastKnownName();
        boolean removed = claim.removeMember(member.uuid());
        if (!removed) {
            text.send(sender, messages.claims().playerNotMember());
            return;
        }

        Storage storage = storageHolder.get();
        storage.claims()
                .saveMembers(claim);

        EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.MEMBER_REMOVED, member.uuid()));

        text.send(sender, messages.claims().memberRemoved(), Map.of(
                "player_head", "<head:" + playerName + ">",
                "name", playerName,
                "claim", claim.name()
        ));
    }

    /**
     * Leaves resize mode. Backs the clickable cancel button of the resize tutorial.
     */
    @Command(names = {"cancelresize", "resizecancel"})
    public void cancelResize(@Sender Player sender) {
        if (!selectionManager.cancelResize(sender)) {
            text.send(sender, messagesHolder.get().claims().resizing().notResizing());
        }
    }
}