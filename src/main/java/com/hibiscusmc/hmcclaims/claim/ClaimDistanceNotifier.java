package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.List;
import java.util.Map;

@Singleton
public class ClaimDistanceNotifier {

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private TextUtil text;

    /**
     * Warns the player and every online neighbour owner about claims that stayed too close after a resize.
     */
    public void notifyTolerated(@NotNull Player player, @NotNull List<NearbyClaim> tolerated) {
        if (tolerated.isEmpty()) {
            return;
        }

        Messages.Claims.Selecting messages = messagesHolder.get().claims().selecting();
        int largest = tolerated.stream().mapToInt(NearbyClaim::requiredDistance).max().orElse(0);

        text.send(player, messages.claimStillTooClose(), Map.of("distance", largest + ""));

        for (NearbyClaim nearby : tolerated) {
            Player owner = Bukkit.getPlayer(nearby.owner());

            if (owner == null) {
                continue;
            }

            text.send(owner, messages.neighbourClaimTooClose(), Map.of(
                    "player", player.getName(),
                    "claim", nearby.name(),
                    "distance", nearby.requiredDistance() + ""
            ));
        }
    }
}
