package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.api.event.ClaimAccessChangeEvent;
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.EventUtil;
import net.minecraft.server.players.NameAndId;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.UUID;

@Singleton
public class ClaimTransfers {

    @Inject
    private ClaimManager claimManager;

    @Inject
    private UserManager userManager;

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