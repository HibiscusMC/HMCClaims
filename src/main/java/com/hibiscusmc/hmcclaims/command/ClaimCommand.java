package com.hibiscusmc.hmcclaims.command;

import com.hibiscusmc.hmcclaims.api.event.ClaimAccessChangeEvent;
import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.ClaimAccess;
import com.hibiscusmc.hmcclaims.claim.ClaimApprovals;
import com.hibiscusmc.hmcclaims.claim.ClaimBans;
import com.hibiscusmc.hmcclaims.claim.ClaimEjector;
import com.hibiscusmc.hmcclaims.claim.ClaimExpander;
import com.hibiscusmc.hmcclaims.claim.ClaimInspector;
import com.hibiscusmc.hmcclaims.claim.ClaimManager;
import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.claim.ClaimShrinker;
import com.hibiscusmc.hmcclaims.claim.ClaimTransfers;
import com.hibiscusmc.hmcclaims.claim.NeighbourAllowlist;
import com.hibiscusmc.hmcclaims.claim.TrustedClaims;
import com.hibiscusmc.hmcclaims.claim.permission.Permission;
import com.hibiscusmc.hmcclaims.command.argument.BannedMember;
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
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.ChatPages;
import com.hibiscusmc.hmcclaims.util.EventUtil;
import com.hibiscusmc.hmcclaims.util.PlaceholderUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import it.unimi.dsi.fastutil.objects.Object2BooleanArrayMap;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import net.minecraft.server.players.NameAndId;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.Nullable;
import team.hypox.command.core.annotation.Command;
import team.hypox.command.core.annotation.Flag;
import team.hypox.command.core.annotation.Greedy;
import team.hypox.command.core.annotation.OptArg;
import team.hypox.command.core.annotation.Sender;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

@Command(names = {"claim"}, permission = "hmcclaims.commands.claim")
public class ClaimCommand implements CommandClass {

    private static final long SHOW_MARK_MILLIS = TimeUnit.SECONDS.toMillis(15);

    @Inject
    private ClaimAccess access;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private ClaimExpander expander;

    @Inject
    private ClaimApprovals approvals;

    @Inject
    private NeighbourAllowlist neighbourAllowlist;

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
    private ClaimBans claimBans;

    @Inject
    private ClaimEjector ejector;

    @Inject
    private ClaimInspector inspector;

    @Inject
    private PlaceholderUtil placeholders;

    @Inject
    private ClaimShrinker shrinker;

    @Inject
    private ClaimTransfers claimTransfers;

    @Inject
    private TrustedClaims trustedClaims;

    @Inject
    private UserManager userManager;

    @Inject
    private ChatPages chatPages;

    @Inject
    private TextUtil text;

    @Command(permission = "hmcclaims.commands.claim.info")
    public void root(@Sender Player sender) {
        info(sender);
    }

    @Command(names = {"info"}, permission = "hmcclaims.commands.claim.info")
    public void info(@Sender Player sender) {
        Messages messages = messagesHolder.get();

        Claim claim = claimManager.getClaimAt(sender.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(sender, messages.commands().notInClaim());
            return;
        }

        if (!access.canOpen(sender, claim)) {
            sendClaimSummary(sender, claim);
            return;
        }

        menus.open(ClaimMemberListGui.class, sender, new GuiMetadata(claim));
    }

    @Command(names = {"delete"}, permission = "hmcclaims.commands.claim.delete")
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

        if (!access.isOwner(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        if (amount <= 0) {
            text.send(sender, messages.claims().expanding().invalidAmount());
            return;
        }

        expander.prompt(sender, claim, sender.getFacing(), amount);
    }

    @Command(names = {"shrink"}, permission = "hmcclaims.commands.claim.shrink")
    public void shrinkStandingClaim(@Sender Player sender, int amount) {
        Claim claim = requireStandingClaim(sender);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (!access.isOwner(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        if (amount <= 0) {
            text.send(sender, messages.claims().expanding().invalidAmount());
            return;
        }

        shrinker.prompt(sender, claim, sender.getFacing(), amount);
    }

    @Command(names = {"rename"}, permission = "hmcclaims.commands.claim.rename")
    public void renameStandingClaim(@Sender Player sender, @Greedy String name) {
        Claim claim = requireStandingClaim(sender);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (!access.isOwner(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        try {
            claim.rename(name);
        } catch (IllegalArgumentException e) {
            text.send(sender, messages.claims().invalidClaimName());
            return;
        }

        storageHolder.get().claims()
                .saveClaimName(claim);

        text.send(sender, messages.commands().claim().renamed(), Map.of("claim", claim.name()));
    }

    @Command(names = {"transfer"}, permission = "hmcclaims.commands.claim.transfer")
    public void transferStandingClaim(@Sender Player sender, Player player, @Flag("confirm") Optional<String> confirmedClaim) {
        Claim standing = requireStandingClaim(sender);
        if (standing == null) {
            return;
        }

        Claim claim = standing.main() != null ? standing.main() : standing;
        Messages messages = messagesHolder.get();

        if (!access.isOwner(sender, claim)) {
            text.send(sender, messages.commands().notYourClaim());
            return;
        }

        NameAndId target = new NameAndId(player.getUniqueId(), player.getName());
        if (!claimTransfers.verifyTransferRecipient(sender, claim, target)) {
            return;
        }

        if (!claim.claimId().toString().equals(confirmedClaim.orElse(null))) {
            sendTransferPrompt(sender, claim, target);
            return;
        }

        User recipient = userManager.getUser(target.id()).orElseThrow();

        text.send(sender, messages.claims().claimTransferred(), Map.of(
                "name", target.name(),
                "player_head", "<head:" + target.name() + ">",
                "claim", claim.name()
        ));

        claimTransfers.transferOwnership(claim, target, recipient);
        claimTransfers.notifyNewOwner(claim, target);
    }

    @Command(names = {"trusted"}, permission = "hmcclaims.commands.claim.trusted")
    public void listTrustedClaims(@Sender Player sender, @OptArg("1") int page) {
        trustedClaims.sendTrustedClaims(sender, page);
    }

    @Command(names = {"approve"}, permission = "hmcclaims.commands.claim.approve")
    public void approveNearbyClaim(@Sender Player sender, Player requester) {
        approvals.approveRequest(sender, requester);
    }

    @Command(names = {"deny"}, permission = "hmcclaims.commands.claim.deny")
    public void denyNearbyClaim(@Sender Player sender, Player requester) {
        approvals.denyRequest(sender, requester);
    }

    @Command(names = {"allow"}, permission = "hmcclaims.commands.claim.allow")
    public void allowNeighbour(@Sender Player sender, @PlayerName String playerName) {
        playerResolver.resolve(playerName, player -> {
            if (!sender.isOnline()) {
                return;
            }

            Messages messages = messagesHolder.get();
            Messages.Claims.Approval approval = messages.claims().approval();

            if (player == null) {
                text.send(sender, messages.commands().playerNotFound());
                return;
            }

            UUID senderId = sender.getUniqueId();
            if (player.id().equals(senderId)) {
                text.send(sender, approval.cantAllowSelf());
                return;
            }

            if (!neighbourAllowlist.allowNeighbour(senderId, player)) {
                text.send(sender, approval.alreadyAllowed(), Map.of("player", player.name()));
                return;
            }

            text.send(sender, approval.allowed(), Map.of("player", player.name()));

            Player target = Bukkit.getPlayer(player.id());
            if (target == null) {
                return;
            }

            text.send(target, approval.allowedByOwner(), Map.of("player", sender.getName()));

            if (approvals.isAwaitingApproval(senderId, player.id())) {
                approvals.approveRequest(sender, target);
            }
        });
    }

    @Command(names = {"disallow"}, permission = "hmcclaims.commands.claim.disallow")
    public void disallowNeighbour(@Sender Player sender, AllowedNeighbour neighbour) {
        Messages.Claims.Approval approval = messagesHolder.get().claims().approval();

        if (!neighbourAllowlist.disallowNeighbour(sender.getUniqueId(), neighbour.playerId())) {
            text.send(sender, approval.notAllowed());
            return;
        }

        text.send(sender, approval.disallowed(), Map.of("player", neighbour.playerName()));
    }

    @Command(names = {"allowed"}, permission = "hmcclaims.commands.claim.allowed")
    public void listAllowedNeighbours(@Sender Player sender, @OptArg("1") int page) {
        Messages.Claims.Approval approval = messagesHolder.get().claims().approval();
        List<AllowedNeighbour> neighbours = neighbourAllowlist.listAllowedNeighbours(sender.getUniqueId());

        if (neighbours.isEmpty()) {
            text.send(sender, approval.noAllowedPlayers());
            return;
        }

        ChatPages.Page<AllowedNeighbour> shownPage = chatPages.slicePage(neighbours, page);

        text.send(sender, approval.allowedHeader(), Map.of(
                "amount", neighbours.size() + "",
                "page", shownPage.number() + "",
                "pages", shownPage.total() + ""
        ));

        for (AllowedNeighbour neighbour : shownPage.entries()) {
            text.send(sender, approval.allowedEntry(), Map.of("player", neighbour.playerName()));
        }

        chatPages.sendPageButtons(sender, "/claim allowed", shownPage);
    }

    @Command(names = {"add", "trust"}, permission = "hmcclaims.commands.claim.add")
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
    @Command(names = {"cancelresize", "resizecancel"}, permission = "hmcclaims.commands.claim.cancelresize")
    public void cancelResize(@Sender Player sender) {
        if (!selectionManager.cancelResize(sender)) {
            text.send(sender, messagesHolder.get().claims().resizing().notResizing());
        }
    }

    @Command(names = {"help"}, permission = "hmcclaims.commands.claim.help")
    public void showHelp(@Sender Player sender) {
        Messages.Commands.ClaimCommands messages = messagesHolder.get().commands().claim();

        text.send(sender, messages.helpHeader());

        for (Map.Entry<String, Messages.Commands.HelpEntry> entry : messages.help().entrySet()) {
            if (!sender.hasPermission("hmcclaims.commands.claim." + entry.getKey())) {
                continue;
            }

            Component line = text.parseWithPrefix(messages.helpLine(), sender, Map.<String, Object>of(
                    "usage", Component.text(entry.getValue().usage()),
                    "description", entry.getValue().description()
            ));

            sender.sendMessage(line.clickEvent(ClickEvent.suggestCommand("/claim " + entry.getKey() + " ")));
        }
    }

    @Command(names = {"leave"}, permission = "hmcclaims.commands.claim.leave")
    public void leaveClaim(@Sender Player sender) {
        Claim claim = requireStandingClaim(sender);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (claim.owner().equals(sender.getUniqueId())) {
            text.send(sender, messages.commands().claim().cantLeaveOwnClaim());
            return;
        }

        if (!removeOwnMembership(sender, claim)) {
            text.send(sender, messages.commands().claim().notAMember());
            return;
        }

        if (claim.main() == null) {
            for (Claim subClaim : claim.subClaims()) {
                removeOwnMembership(sender, subClaim);
            }
        }

        text.send(sender, messages.commands().claim().left(), Map.of("claim", claim.name()));
    }

    @Command(names = {"ban"}, permission = "hmcclaims.commands.claim.ban")
    public void banPlayer(@Sender Player sender, @PlayerName String player) {
        Claim claim = requireStandingClaim(sender);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (!holdsBanPermission(sender, claim)) {
            text.send(sender, messages.commands().noPermission());
            return;
        }

        playerResolver.resolve(player, target -> {
            if (target == null) {
                text.send(sender, messages.commands().playerNotFound());
                return;
            }

            if (claimManager.getClaim(claim.claimId()).orElse(null) != claim) {
                text.send(sender, messages.commands().notInClaim());
                return;
            }

            ClaimMember actor = access.actor(sender, claim).orElse(null);
            if (actor == null || !actor.hasPermission(Permission.BAN_MEMBERS)) {
                text.send(sender, messages.commands().noPermission());
                return;
            }

            ClaimMember member = claim.getMember(target.id())
                    .orElseGet(() -> new ClaimMember(
                            target.id(), claim, target.name(),
                            claim.roleRegistry().defaultRole(), new Object2BooleanArrayMap<>()
                    ));

            if (target.id().equals(sender.getUniqueId()) || target.id().equals(claim.owner()) || !actor.canManage(member)) {
                text.send(sender, messages.claims().cantBanMember());
                return;
            }

            if (member.banned()) {
                text.send(sender, messages.claims().memberAlreadyBanned());
                return;
            }

            claimBans.banPlayer(claim, target);

            text.send(sender, messages.claims().memberBanned(), Map.of(
                    "player_head", "<head:" + target.name() + ">",
                    "name", target.name(),
                    "claim", claim.name()
            ));
        });
    }

    @Command(names = {"unban"}, permission = "hmcclaims.commands.claim.unban")
    public void unbanPlayer(@Sender Player sender, @BannedMember ClaimMember member) {
        Claim claim = requireStandingClaim(sender);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (!holdsBanPermission(sender, claim)) {
            text.send(sender, messages.commands().noPermission());
            return;
        }

        if (claim.getMember(member.uuid()).orElse(null) != member || !member.banned()) {
            text.send(sender, messages.commands().claim().playerNotBanned());
            return;
        }

        claimBans.unbanMember(claim, member);

        text.send(sender, messages.commands().claim().memberUnbanned(), Map.of(
                "name", member.lastKnownName(),
                "claim", claim.name()
        ));
    }

    @Command(names = {"kick"}, permission = "hmcclaims.commands.claim.kick")
    public void kickPlayer(@Sender Player sender, Player player) {
        Claim claim = requireStandingClaim(sender);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        ClaimMember actor = access.actor(sender, claim).orElse(null);
        if (actor == null || !actor.hasPermission(Permission.BAN_MEMBERS)) {
            text.send(sender, messages.commands().noPermission());
            return;
        }

        if (!claim.region().contains(player.getLocation())) {
            text.send(sender, messages.commands().claim().kickTargetOutside(), Map.of("name", player.getName()));
            return;
        }

        ClaimMember member = claim.getMember(player.getUniqueId()).orElse(null);

        if (player.equals(sender)
                || player.getUniqueId().equals(claim.owner())
                || access.isBypassing(player)
                || (member != null && !actor.canManage(member))) {
            text.send(sender, messages.commands().claim().cantKick());
            return;
        }

        ejector.sendOut(player);

        text.send(sender, messages.commands().claim().kicked(), Map.of(
                "name", player.getName(),
                "claim", claim.name()
        ));
        text.send(player, messages.commands().claim().kickedFromClaim(), Map.of("claim", claim.name()));
    }

    @Command(names = {"lock"}, permission = "hmcclaims.commands.claim.lock")
    public void lockClaim(@Sender Player sender) {
        changeLockState(sender, true);
    }

    @Command(names = {"unlock"}, permission = "hmcclaims.commands.claim.unlock")
    public void unlockClaim(@Sender Player sender) {
        changeLockState(sender, false);
    }

    @Command(names = {"show"}, permission = "hmcclaims.commands.claim.show")
    public void showClaimBorders(@Sender Player sender) {
        if (!inspector.inspectClaimsAt(sender, sender.getLocation(), SHOW_MARK_MILLIS)) {
            text.send(sender, messagesHolder.get().commands().notInClaim());
        }
    }

    private @Nullable Claim requireStandingClaim(Player player) {
        Claim claim = claimManager.getClaimAt(player.getLocation())
                .orElse(null);

        if (claim == null) {
            text.send(player, messagesHolder.get().commands().notInClaim());
        }

        return claim;
    }

    private void sendTransferPrompt(Player player, Claim claim, NameAndId target) {
        Messages messages = messagesHolder.get();
        String command = "/claim transfer " + target.name() + " --confirm " + claim.claimId();

        player.sendMessage(text.parseWithPrefix(messages.commands().claim().transferPrompt(), player, Map.<String, Object>of(
                "name", target.name(),
                "claim", claim.name(),
                "confirm", chatPages.buildCommandButton(player, messages.commands().admin().confirmButton(), command),
                "command", Component.text(command)
        )));
    }

    private void sendClaimSummary(Player player, Claim claim) {
        Map<String, String> data = placeholders.claimInfo(claim);
        data.put("owner", claimManager.resolveOwnerName(claim.claimId(), claim.owner()));

        text.send(player, messagesHolder.get().commands().claim().summary(), data);
    }

    private boolean holdsBanPermission(Player player, Claim claim) {
        return access.actor(player, claim)
                .map(member -> member.hasPermission(Permission.BAN_MEMBERS))
                .orElse(false);
    }

    private boolean removeOwnMembership(Player player, Claim claim) {
        ClaimMember member = claim.getMember(player.getUniqueId()).orElse(null);

        if (member == null || member.banned() || !claim.removeMember(member.uuid())) {
            return false;
        }

        storageHolder.get().claims()
                .saveMembers(claim);

        EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.MEMBER_REMOVED, member.uuid()));

        return true;
    }

    private void changeLockState(Player player, boolean locked) {
        Claim claim = requireStandingClaim(player);
        if (claim == null) {
            return;
        }

        Messages messages = messagesHolder.get();

        if (!access.isOwner(player, claim)) {
            text.send(player, messages.commands().notYourClaim());
            return;
        }

        Messages.Commands.ClaimCommands lockMessages = messages.commands().claim();

        if (claim.locked() == locked) {
            text.send(player, locked ? lockMessages.alreadyLocked() : lockMessages.alreadyUnlocked(), Map.of("claim", claim.name()));
            return;
        }

        claim.locked(locked);
        storageHolder.get().claims()
                .saveClaimMeta(claim);

        if (locked) {
            EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.CLAIM_LOCKED, null));
        }

        text.send(player, locked ? lockMessages.locked() : lockMessages.unlocked(), Map.of("claim", claim.name()));
    }
}