package com.hibiscusmc.hmcclaims.command;

import com.hibiscusmc.hmcclaims.config.Messages;
import io.papermc.paper.command.brigadier.CommandSourceStack;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.minimessage.MiniMessage;
import net.kyori.adventure.text.minimessage.tag.resolver.Placeholder;
import net.kyori.adventure.text.minimessage.tag.resolver.TagResolver;
import org.jetbrains.annotations.NotNull;
import team.hypox.command.core.feedback.MessageKey;
import team.hypox.command.core.feedback.MessageKeys;
import team.hypox.command.core.feedback.MessageProvider;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

@Singleton
public class CommandMessages implements MessageProvider<CommandSourceStack> {

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @NotNull
    @Override
    public Component renderMessage(@NotNull CommandSourceStack source, @NotNull MessageKey key, @NotNull TagResolver placeholders) {
        Messages messages = messagesHolder.get();
        String template = findTemplate(messages, key);

        return MiniMessage.miniMessage().deserialize(template, TagResolver.resolver(
                Placeholder.parsed("prefix", messages.prefix()),
                placeholders
        ));
    }

    private String findTemplate(Messages messages, MessageKey key) {
        String override = messages.commands().framework().get(key.key());

        if (override != null) {
            return override;
        }

        if (key.equals(MessageKeys.COMMAND_NO_PERMISSION)) {
            return messages.commands().noPermission();
        }

        if (key.equals(MessageKeys.PLAYER_NOT_FOUND) || key.equals(MessageKeys.PLAYER_NOT_FOUND_DID_YOU_MEAN)) {
            return messages.commands().playerNotFound();
        }

        if (key.equals(MessageKeys.SENDER_MUST_SPECIFY_TARGET)) {
            return messages.commands().missingPlayer();
        }

        return key.defaultMiniMessage();
    }
}
