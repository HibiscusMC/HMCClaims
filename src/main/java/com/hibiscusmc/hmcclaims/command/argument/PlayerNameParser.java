package com.hibiscusmc.hmcclaims.command.argument;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.command.core.argument.ArgumentContext;
import team.hypox.command.core.argument.ArgumentInput;
import team.hypox.command.core.argument.ArgumentParser;
import team.hypox.command.core.argument.ArgumentShape;
import team.hypox.command.core.suggestion.SuggestionContext;
import team.hypox.command.core.suggestion.SuggestionSink;
import team.unnamed.inject.Singleton;

@Singleton
public class PlayerNameParser implements ArgumentParser<String> {

    @Override
    public String parseArgument(@NotNull ArgumentInput input, @NotNull ArgumentContext context) {
        return input.text();
    }

    @NotNull
    @Override
    public ArgumentShape shape() {
        return ArgumentShape.word();
    }

    @Override
    public void suggestArguments(@NotNull SuggestionContext context, @NotNull SuggestionSink sink) {
        Player viewer = context.sender(Player.class);

        for (Player player : Bukkit.getOnlinePlayers()) {
            if (viewer != null && !viewer.canSee(player)) {
                continue;
            }

            sink.suggest(player.getName());
        }
    }
}
