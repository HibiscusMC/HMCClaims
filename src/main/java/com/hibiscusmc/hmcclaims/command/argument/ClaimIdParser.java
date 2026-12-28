package com.hibiscusmc.hmcclaims.command.argument;

import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.ClaimManager;
import com.hibiscusmc.hmcclaims.claim.RawClaim;
import com.hibiscusmc.hmcclaims.claim.UnloadedClaims;
import net.kyori.adventure.text.Component;
import org.bukkit.Bukkit;
import org.bukkit.OfflinePlayer;
import org.bukkit.entity.Player;
import org.bukkit.plugin.Plugin;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.command.core.argument.ArgumentContext;
import team.hypox.command.core.argument.ArgumentInput;
import team.hypox.command.core.argument.ArgumentParser;
import team.hypox.command.core.argument.ArgumentShape;
import team.hypox.command.core.suggestion.SuggestionContext;
import team.hypox.command.core.suggestion.SuggestionSink;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.Set;
import java.util.UUID;
import java.util.concurrent.CompletableFuture;

@Singleton
public class ClaimIdParser implements ArgumentParser<String> {

    private static final int SHORT_ID_LENGTH = 8;

    @Inject
    private Plugin plugin;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private UnloadedClaims unloadedClaims;

    @Override
    public String parseArgument(@NotNull ArgumentInput input, @NotNull ArgumentContext context) {
        return input.text();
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
                () -> suggestClaimIds(context, sink),
                Bukkit.getScheduler().getMainThreadExecutor(plugin)
        );
    }

    protected void suggestClaimIds(@NotNull SuggestionContext context, @NotNull SuggestionSink sink) {
        UUID owner = findNamedOwner(context);

        if (owner != null) {
            suggestOwnedClaims(owner, sink);
            return;
        }

        Player player = context.sender(Player.class);

        if (player == null) {
            return;
        }

        for (Claim claim : claimManager.getClaimsAt(player.getLocation())) {
            suggestClaim(claim.claimId(), claim.name(), sink);
        }
    }

    private @Nullable UUID findNamedOwner(SuggestionContext context) {
        String name = context.optionalArgument("player", String.class).orElse(null);

        if (name == null) {
            return null;
        }

        Player online = Bukkit.getPlayerExact(name);
        if (online != null) {
            return online.getUniqueId();
        }

        OfflinePlayer cached = Bukkit.getOfflinePlayerIfCached(name);

        return cached != null && cached.hasPlayedBefore() ? cached.getUniqueId() : null;
    }

    private void suggestOwnedClaims(UUID owner, SuggestionSink sink) {
        for (Claim claim : claimManager.getPlayerClaims(owner)) {
            suggestClaim(claim.claimId(), claim.name(), sink);
        }

        for (RawClaim raw : unloadedClaims.players().getOrDefault(owner, Set.of())) {
            suggestClaim(raw.claimId(), raw.name(), sink);

            for (RawClaim subClaim : raw.subClaims()) {
                suggestClaim(subClaim.claimId(), subClaim.name(), sink);
            }
        }
    }

    private void suggestClaim(UUID claimId, String name, SuggestionSink sink) {
        sink.suggest(claimId.toString().substring(0, SHORT_ID_LENGTH), Component.text(name));
    }
}