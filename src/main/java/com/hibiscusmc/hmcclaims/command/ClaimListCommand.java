package com.hibiscusmc.hmcclaims.command;

import com.hibiscusmc.hmcclaims.gui.impl.ClaimListGui;
import com.hibiscusmc.hmcclaims.menu.MenuService;
import org.bukkit.entity.Player;
import team.hypox.command.core.annotation.Command;
import team.hypox.command.core.annotation.Sender;
import team.unnamed.inject.Inject;

@Command(names = {"claimlist", "claims"}, permission = "hmcclaims.commands.list")
public class ClaimListCommand implements CommandClass {

    @Inject
    private MenuService menus;

    @Command
    public void list(@Sender Player sender) {
        menus.open(ClaimListGui.class, sender);
    }
}