package com.hibiscusmc.hmcclaims.util;

import com.hibiscusmc.hmcclaims.config.Messages;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.event.ClickEvent;
import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.List;
import java.util.Map;

/**
 * Paged chat lists and the clickable buttons that go with them.
 */
@Singleton
public class ChatPages {

    private static final int ENTRIES_PER_PAGE = 10;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    public record Page<T>(List<T> entries, int number, int total) {
    }

    /**
     * The entries of the requested page, clamped to the existing ones. The list must not be empty.
     */
    public <T> @NotNull Page<T> slicePage(@NotNull List<T> entries, int requestedPage) {
        int total = (entries.size() + ENTRIES_PER_PAGE - 1) / ENTRIES_PER_PAGE;
        int number = Math.clamp(requestedPage, 1, total);
        int end = Math.min(entries.size(), number * ENTRIES_PER_PAGE);

        return new Page<>(entries.subList((number - 1) * ENTRIES_PER_PAGE, end), number, total);
    }

    /**
     * Sends the previous and next buttons, which run the command followed by the page number. Sends nothing for a single page.
     */
    public void sendPageButtons(@NotNull CommandSender sender, @NotNull String command, @NotNull Page<?> page) {
        if (page.total() <= 1) {
            return;
        }

        Messages.Commands.Admin messages = messagesHolder.get().commands().admin();

        Component previous = page.number() > 1
                ? buildCommandButton(sender, messages.previousPageButton(), command + " " + (page.number() - 1))
                : Component.empty();
        Component next = page.number() < page.total()
                ? buildCommandButton(sender, messages.nextPageButton(), command + " " + (page.number() + 1))
                : Component.empty();

        sender.sendMessage(text.parseWithPrefix(messages.pageButtons(), sender, Map.<String, Object>of(
                "previous", previous,
                "next", next
        )));
    }

    public @NotNull Component buildCommandButton(@NotNull CommandSender sender, @NotNull String label, @NotNull String command) {
        return text.parseWithPrefix(label, sender, false)
                .clickEvent(ClickEvent.runCommand(command));
    }
}