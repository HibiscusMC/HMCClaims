package com.hibiscusmc.hmcclaims.service;

import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.command.CommandClass;
import com.hibiscusmc.hmcclaims.command.CommandMessages;
import com.hibiscusmc.hmcclaims.command.argument.ClaimMemberParser;
import com.hibiscusmc.hmcclaims.command.argument.Member;
import com.hibiscusmc.hmcclaims.command.argument.PlayerName;
import com.hibiscusmc.hmcclaims.command.argument.PlayerNameParser;
import org.bukkit.plugin.Plugin;
import team.hypox.command.paper.PaperCommandManager;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Injector;

import java.util.Set;

public class CommandService implements Service {

    @Inject
    private Plugin plugin;

    @Inject
    private Injector moduleInjector;

    @Inject
    private Set<CommandClass> commands;

    @Inject
    private CommandMessages commandMessages;

    @Inject
    private PlayerNameParser playerNameParser;

    @Inject
    private ClaimMemberParser claimMemberParser;

    @Override
    public void start() {
        PaperCommandManager manager = PaperCommandManager.builder(plugin)
                .messages(commandMessages)
                .instances(moduleInjector::getInstance)
                .arguments(registry -> registry
                        .bindQualifiedParser(String.class, PlayerName.class, playerNameParser)
                        .bindQualifiedParser(ClaimMember.class, Member.class, claimMemberParser))
                .build();

        for (CommandClass command : commands) {
            manager.registerAnnotated(command);
        }
    }

    @Override
    public void reload() {
    }

    @Override
    public void stop() {
    }
}
