package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.api.event.ClaimAccessChangeEvent;
import com.hibiscusmc.hmcclaims.storage.StorageHolder;
import com.hibiscusmc.hmcclaims.util.EventUtil;
import it.unimi.dsi.fastutil.objects.Object2BooleanArrayMap;
import net.minecraft.server.players.NameAndId;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.time.Instant;

/**
 * Bans and unbans players from claims. Callers are responsible for checking who may do it.
 */
@Singleton
public class ClaimBans {

    @Inject
    private StorageHolder storageHolder;

    /**
     * Bans the player from the claim, adding them as a member first if needed, and saves it.
     */
    public void banPlayer(@NotNull Claim claim, @NotNull NameAndId target) {
        ClaimMember member = claim.getMember(target.id()).orElse(null);

        if (member == null) {
            member = claim.addMember(target);
        }

        member.role(claim.roleRegistry().defaultRole());
        member.permissions(new Object2BooleanArrayMap<>());
        member.joinedTimestamp(Instant.now());
        member.banned(true);

        storageHolder.get().claims().saveMembers(claim);

        EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.MEMBER_BANNED, member.uuid()));
    }

    /**
     * Lifts the ban by removing the banned membership, and saves the claim.
     */
    public void unbanMember(@NotNull Claim claim, @NotNull ClaimMember member) {
        claim.removeMember(member.uuid());
        storageHolder.get().claims().saveMembers(claim);

        EventUtil.call(new ClaimAccessChangeEvent(claim, ClaimAccessChangeEvent.Cause.MEMBER_REMOVED, member.uuid()));
    }
}