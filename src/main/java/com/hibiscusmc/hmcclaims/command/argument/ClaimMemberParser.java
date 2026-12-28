package com.hibiscusmc.hmcclaims.command.argument;

import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.config.Messages;
import org.jetbrains.annotations.NotNull;
import team.unnamed.inject.Singleton;

import java.util.Set;

@Singleton
public class ClaimMemberParser extends ClaimMemberNameParser {

    @Override
    protected @NotNull Set<ClaimMember> listCandidates(@NotNull Claim claim) {
        return claim.members();
    }

    @Override
    protected @NotNull String missingMemberMessage(@NotNull Messages messages) {
        return messages.claims().playerNotMember();
    }
}