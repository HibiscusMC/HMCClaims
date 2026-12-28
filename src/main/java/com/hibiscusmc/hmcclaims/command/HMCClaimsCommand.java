package com.hibiscusmc.hmcclaims.command;

import com.hibiscusmc.hmcclaims.claim.ClaimAccess;
import com.hibiscusmc.hmcclaims.claim.ClaimAdministration;
import com.hibiscusmc.hmcclaims.command.argument.ClaimId;
import com.hibiscusmc.hmcclaims.command.argument.ClaimIdOrAll;
import com.hibiscusmc.hmcclaims.command.argument.PlayerName;
import com.hibiscusmc.hmcclaims.config.ConfigRegistry;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.form.FormRegistry;
import com.hibiscusmc.hmcclaims.gui.GuiRegistry;
import com.hibiscusmc.hmcclaims.selection.DisabledWorlds;
import com.hibiscusmc.hmcclaims.service.Service;
import com.hibiscusmc.hmcclaims.user.User;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.Logger;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.command.CommandSender;
import org.bukkit.entity.Player;
import team.hypox.command.core.annotation.Command;
import team.hypox.command.core.annotation.Flag;
import team.hypox.command.core.annotation.OptArg;
import team.hypox.command.core.annotation.Sender;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;

import java.util.Optional;
import java.util.Set;

@Command(names = {"hmcclaims", "claimsadmin"}, permission = "hmcclaims.commands.admin")
public class HMCClaimsCommand implements CommandClass {

    @Inject
    private Set<Service> services;

    @Inject
    private ConfigHolder<Messages> messages;

    @Inject
    private ConfigRegistry configs;

    @Inject
    private DisabledWorlds disabledWorlds;

    @Inject
    private GuiRegistry guis;

    @Inject
    private FormRegistry forms;

    @Inject
    private UserManager users;

    @Inject
    private ClaimAdministration administration;

    @Inject
    private TextUtil text;

    @Command(names = "reload", permission = "hmcclaims.commands.admin.reload")
    public void reload(@Sender CommandSender sender) {
        for (Service service : services) {
            service.reload();
        }

        try {
            configs.reloadAll();
            disabledWorlds.clear();

            guis.reload();
            forms.reload();

            text.send(sender, messages.get().pluginReload());
        } catch (Exception e) {
            sender.sendRichMessage("<red>Plugin reload failed! See console for more information.");
            Logger.error("Plugin reload failed!", e);
        }
    }

    @Command(names = "bypass", permission = ClaimAccess.BYPASS_PERMISSION)
    public void bypass(@Sender Player sender) {
        User user = users.getUser(sender.getUniqueId()).orElse(null);

        if (user == null) {
            return;
        }

        boolean enabled = !user.bypassMode();

        user.bypassMode(enabled);

        text.send(sender, enabled ? messages.get().bypassEnabled() : messages.get().bypassDisabled());
    }

    @Command(names = "list", permission = "hmcclaims.commands.admin.list")
    public void listClaims(@Sender CommandSender sender, @PlayerName String player, @OptArg("1") int page) {
        administration.listClaims(sender, player, page);
    }

    @Command(names = "inactive", permission = "hmcclaims.commands.admin.inactive")
    public void listInactiveOwners(@Sender CommandSender sender, int days, @OptArg("1") int page) {
        administration.listInactiveOwners(sender, days, page);
    }

    @Command(names = "info", permission = "hmcclaims.commands.admin.info")
    public void showClaimDetails(@Sender CommandSender sender, @ClaimId Optional<String> claim) {
        administration.showClaimDetails(sender, claim.orElse(null));
    }

    @Command(names = "tp", permission = "hmcclaims.commands.admin.tp")
    public void teleportToClaim(@Sender Player sender, @PlayerName String player, @ClaimId Optional<String> claim) {
        administration.teleportToClaim(sender, player, claim.orElse(null));
    }

    @Command(names = "delete", permission = "hmcclaims.commands.admin.delete")
    public void deleteClaims(
            @Sender CommandSender sender,
            @PlayerName String player,
            @ClaimIdOrAll String claim,
            @Flag("confirm") boolean confirm
    ) {
        administration.deleteClaims(sender, player, claim, confirm);
    }

    @Command(names = "transfer", permission = "hmcclaims.commands.admin.transfer")
    public void transferClaim(@Sender CommandSender sender, @PlayerName String recipient, @ClaimId Optional<String> claim) {
        administration.transferClaim(sender, recipient, claim.orElse(null));
    }
}