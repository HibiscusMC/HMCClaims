package com.hibiscusmc.hmcclaims.command.argument;

import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.ClaimAccess;
import com.hibiscusmc.hmcclaims.claim.ClaimManager;
import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import team.hypox.command.core.argument.ArgumentContext;
import team.hypox.command.core.argument.ArgumentInput;
import team.hypox.command.core.argument.ArgumentParser;
import team.hypox.command.core.argument.ArgumentShape;
import team.hypox.command.core.feedback.CommandFailure;
import team.hypox.command.core.suggestion.SuggestionContext;
import team.hypox.command.core.suggestion.SuggestionSink;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;

import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;

/**
 * Matches a name against some of the memberships of the claim the sender is standing in.
 */
public abstract class ClaimMemberNameParser implements ArgumentParser<ClaimMember> {

    @Inject
    private Plugin plugin;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private ClaimAccess access;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * The memberships that can be named.
     */
    protected abstract @NotNull Set<ClaimMember> listCandidates(@NotNull Claim claim);

    /**
     * The message sent when no candidate has the typed name.
     */
    protected abstract @NotNull String missingMemberMessage(@NotNull Messages messages);

    @Override
    public ClaimMember parseArgument(@NotNull ArgumentInput input, @NotNull ArgumentContext context) {
        Messages messages = messagesHolder.get();
        Player player = context.sender(Player.class);

        if (player == null) {
            throw new CommandFailure(text.parseWithPrefix(messages.commands().notInClaim(), null, Map.of()));
        }

        Claim claim = claimManager.getClaimAt(player.getLocation())
                .orElse(null);

        if (claim == null) {
            throw new CommandFailure(text.parseWithPrefix(messages.commands().notInClaim(), player, Map.of()));
        }

        if (!access.canOpen(player, claim)) {
            throw new CommandFailure(text.parseWithPrefix(messages.commands().notYourClaim(), player, Map.of()));
        }

        for (ClaimMember member : listCandidates(claim)) {
            if (member.lastKnownName().equalsIgnoreCase(input.text())) {
                return member;
            }
        }

        throw new CommandFailure(text.parseWithPrefix(missingMemberMessage(messages), player, Map.of()));
    }

    @NotNull
    @Override
    public ArgumentShape shape() {
        return ArgumentShape.word();
    }

    @NotNull
    @Override
    public CompletableFuture<Void> suggestArgumentsAsync(@NotNull SuggestionContext context, @NotNull SuggestionSink sink) {
        return CompletableFuture.runAsync(
                () -> suggestMembers(context, sink),
                Bukkit.getScheduler().getMainThreadExecutor(plugin)
        );
    }

    private void suggestMembers(SuggestionContext context, SuggestionSink sink) {
        Player player = context.sender(Player.class);

        if (player == null) {
            return;
        }

        Claim claim = claimManager.getClaimAt(player.getLocation())
                .orElse(null);

        if (claim == null || !access.canOpen(player, claim)) {
            return;
        }

        for (ClaimMember member : listCandidates(claim)) {
            sink.suggest(member.lastKnownName());
        }
    }
}