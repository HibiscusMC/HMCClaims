package com.hibiscusmc.hmcclaims.command.argument;

import org.jetbrains.annotations.NotNull;
import team.hypox.command.core.suggestion.SuggestionContext;
import team.hypox.command.core.suggestion.SuggestionSink;
import team.unnamed.inject.Singleton;

@Singleton
public class ClaimIdOrAllParser extends ClaimIdParser {

    @Override
    protected void suggestClaimIds(@NotNull SuggestionContext context, @NotNull SuggestionSink sink) {
        sink.suggest("all");
        super.suggestClaimIds(context, sink);
    }
}