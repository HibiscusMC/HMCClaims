package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.api.event.ClaimAccessChangeEvent;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.EventUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import net.minecraft.server.players.NameAndId;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Map;
import java.util.UUID;

@Singleton
public class ClaimTransfers {

    @Inject
    private ClaimManager claimManager;

    @Inject
    private UserManager userManager;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * Whether the claim can be handed to the target, telling the sender why when it can't. When
     * {@code true}, the target is online and cached. Whether the sender owns the claim isn't checked.
     */
    public boolean verifyTransferRecipient(@NotNull Player sender, @NotNull Claim claim, @NotNull NameAndId target) {
        Messages.Claims messages = messagesHolder.get().claims();

        if (target.id().equals(claim.owner())) {
            text.send(sender, target.id().equals(sender.getUniqueId())
                    ? messages.selfAlreadyOwner()
                    : messages.memberAlreadyOwner());

            return false;
        }

        User recipient = Bukkit.getPlayer(target.id()) == null ? null : userManager.getUser(target.id()).orElse(null);

        if (recipient == null) {
            text.send(sender, messages.transferTargetOffline(), Map.of("name", target.name()));
            return false;
        }

        userManager.calculateUsedBlocks(recipient);

        long required = claim.main() == null ? claim.region().getSurfaceArea() : 0;
        long available = userManager.getRemainingBlocks(recipient);

        if (available < required) {
            text.send(sender, messages.transferNotEnoughBlocks(), Map.of(
                    "name", target.name(),
                    "required_blocks", required + "",
                    "current_blocks", available + ""
            ));

            return false;
        }

        return true;
    }

    public void notifyNewOwner(@NotNull Claim claim, @NotNull NameAndId target) {
        Player player = Bukkit.getPlayer(target.id());

        if (player != null) {
            text.send(player, messagesHolder.get().claims().claimReceived(), Map.of("claim", claim.name()));
        }
    }

    /**
     * Hands the claim and its sub claims to the target and updates both owners' used blocks. Callers
     * are responsible for checking the permissions and the recipient's claim block balance.
     */
    public void transferOwnership(@NotNull Claim claim, @NotNull NameAndId target, @NotNull User recipient) {
        UUID oldOwner = claim.owner();

        claim.transfer(target);
        claimManager.transferClaim(claim, oldOwner, recipient);

        userManager.getUser(oldOwner).ifPresent(userManager::calculateUsedBlocks);
        userManager.calculateUsedBlocks(recipient);

        EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.OWNER_TRANSFERRED, target.id()));
    }
}