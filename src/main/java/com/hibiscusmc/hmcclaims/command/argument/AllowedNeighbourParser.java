package com.hibiscusmc.hmcclaims.command.argument;

import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import com.hibiscusmc.hmcclaims.claim.NeighbourAllowlist;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.entity.Player;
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
import team.unnamed.inject.Singleton;

import java.util.Map;

/**
 * Matches a name against the players the sender allows to claim near their claims.
 */
@Singleton
public class AllowedNeighbourParser implements ArgumentParser<AllowedNeighbour> {

    @Inject
    private NeighbourAllowlist neighbourAllowlist;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    @Override
    public AllowedNeighbour parseArgument(@NotNull ArgumentInput input, @NotNull ArgumentContext context) {
        Messages.Claims.Approval messages = messagesHolder.get().claims().approval();
        Player player = context.sender(Player.class);

        if (player == null) {
            throw new CommandFailure(text.parseWithPrefix(messages.notAllowed(), null, Map.of()));
        }

        for (AllowedNeighbour neighbour : neighbourAllowlist.listAllowedNeighbours(player.getUniqueId())) {
            if (neighbour.playerName().equalsIgnoreCase(input.text())) {
                return neighbour;
            }
        }

        throw new CommandFailure(text.parseWithPrefix(messages.notAllowed(), player, Map.of()));
    }

    @NotNull
    @Override
    public ArgumentShape shape() {
        return ArgumentShape.word();
    }

    @Override
    public void suggestArguments(@NotNull SuggestionContext context, @NotNull SuggestionSink sink) {
        Player player = context.sender(Player.class);

        if (player == null) {
            return;
        }

        for (AllowedNeighbour neighbour : neighbourAllowlist.listAllowedNeighbours(player.getUniqueId())) {
            sink.suggest(neighbour.playerName());
        }
    }
}