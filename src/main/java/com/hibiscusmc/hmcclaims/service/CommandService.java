package com.hibiscusmc.hmcclaims.service;

import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import com.hibiscusmc.hmcclaims.claim.ClaimMember;
import com.hibiscusmc.hmcclaims.command.CommandClass;
import com.hibiscusmc.hmcclaims.command.CommandMessages;
import com.hibiscusmc.hmcclaims.command.argument.AllowedNeighbourParser;
import com.hibiscusmc.hmcclaims.command.argument.BannedClaimMemberParser;
import com.hibiscusmc.hmcclaims.command.argument.BannedMember;
import com.hibiscusmc.hmcclaims.command.argument.ClaimId;
import com.hibiscusmc.hmcclaims.command.argument.ClaimIdOrAll;
import com.hibiscusmc.hmcclaims.command.argument.ClaimIdOrAllParser;
import com.hibiscusmc.hmcclaims.command.argument.ClaimIdParser;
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

    @Inject
    private BannedClaimMemberParser bannedClaimMemberParser;

    @Inject
    private ClaimIdParser claimIdParser;

    @Inject
    private ClaimIdOrAllParser claimIdOrAllParser;

    @Inject
    private AllowedNeighbourParser allowedNeighbourParser;

    @Override
    public void start() {
        PaperCommandManager manager = PaperCommandManager.builder(plugin)
                .messages(commandMessages)
                .instances(moduleInjector::getInstance)
                .arguments(registry -> registry
                        .bindParser(AllowedNeighbour.class, allowedNeighbourParser)
                        .bindQualifiedParser(String.class, PlayerName.class, playerNameParser)
                        .bindQualifiedParser(String.class, ClaimId.class, claimIdParser)
                        .bindQualifiedParser(String.class, ClaimIdOrAll.class, claimIdOrAllParser)
                        .bindQualifiedParser(ClaimMember.class, Member.class, claimMemberParser)
                        .bindQualifiedParser(ClaimMember.class, BannedMember.class, bannedClaimMemberParser))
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