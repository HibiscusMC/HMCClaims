package com.hibiscusmc.hmcclaims.claim;

import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.config.form.DialogsFormConfig;
import com.hibiscusmc.hmcclaims.dialog.type.ConfirmationDialog;
import com.hibiscusmc.hmcclaims.form.FormService;
import com.hibiscusmc.hmcclaims.form.FormText;
import com.hibiscusmc.hmcclaims.form.spec.ModalFormSpec;
import com.hibiscusmc.hmcclaims.marker.BlockMarker;
import com.hibiscusmc.hmcclaims.marker.MarkType;
import com.hibiscusmc.hmcclaims.selection.Selection;
import com.hibiscusmc.hmcclaims.selection.SelectionManager;
import com.hibiscusmc.hmcclaims.user.UserManager;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.concurrent.TimeUnit;

/**
 * Shrinks claims by a number of blocks from one side, after the owner confirms it.
 */
@Singleton
public class ClaimShrinker {

    private static final int MIN_SIDE_LENGTH = 5;

    @Inject
    private ClaimManager claimManager;

    @Inject
    private UserManager userManager;

    @Inject
    private ClaimAccess access;

    @Inject
    private SelectionManager selectionManager;

    @Inject
    private BlockMarker marker;

    @Inject
    private FormService formService;

    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private ConfigHolder<DialogsFormConfig> dialogsFormHolder;

    @Inject
    private TextUtil text;

    private record Plan(ClaimRegion region, long refund, String problem) {
    }

    /**
     * Validates the shrink and asks the player to confirm it.
     *
     * @param player The owner of the claim, or bypassing staff.
     * @param claim  The claim to shrink.
     * @param face   The cardinal side that moves inward.
     * @param amount The number of blocks to remove.
     */
    public void prompt(@NotNull Player player, @NotNull Claim claim, @NotNull BlockFace face, int amount) {
        Messages messages = messagesHolder.get();
        DialogsFormConfig forms = dialogsFormHolder.get();

        if (!access.isOwner(player, claim)) {
            text.send(player, messages.commands().notYourClaim());
            return;
        }

        Plan plan = plan(claim, face, amount);
        if (plan.problem() != null) {
            text.send(player, plan.problem());
            return;
        }

        ClaimRegion region = plan.region();

        Map<String, String> placeholders = new HashMap<>();
        placeholders.put("claim_name", claim.name());
        placeholders.put("amount", amount + "");
        placeholders.put("direction", direction(face));
        placeholders.put("width", (region.maxX() - region.minX() + 1) + "");
        placeholders.put("length", (region.maxZ() - region.minZ() + 1) + "");
        placeholders.put("refund", plan.refund() + "");

        Runnable cancelled = () -> text.send(player, messages.claims().shrinking().cancelled());

        if (formService.isBedrock(player)) {
            DialogsFormConfig.Confirmation config = forms.shrinkClaim();

            formService.send(player, new ModalFormSpec(
                    FormText.line(config.title(), player, placeholders),
                    FormText.block(config.content(), player, placeholders),
                    FormText.line(config.confirm(), player),
                    FormText.line(config.cancel(), player),
                    () -> applyShrink(player, claim, face, amount),
                    cancelled,
                    null
            ));

            return;
        }

        Messages.Dialogs.ShrinkClaim dialog = messages.dialogs().shrinkClaim();

        new ConfirmationDialog()
                .create(dialog.title(), dialog.buttons(), placeholders, dialog.body())
                .onSubmit(() -> applyShrink(player, claim, face, amount))
                .onCancel(cancelled)
                .show(player);
    }

    private void applyShrink(Player player, Claim claim, BlockFace face, int amount) {
        Messages.Claims.Shrinking messages = messagesHolder.get().claims().shrinking();

        boolean registered = claimManager.getClaim(claim.claimId()).orElse(null) == claim;
        if (!registered || !access.isOwner(player, claim)) {
            text.send(player, messages.unavailable());
            return;
        }

        Plan plan = plan(claim, face, amount);
        if (plan.problem() != null) {
            text.send(player, plan.problem());
            return;
        }

        if (!claimManager.resizeClaim(player, claim, plan.region())) {
            return;
        }

        Selection resizing = selectionManager.currentResize(player);
        if (resizing != null && resizing.resizingClaim() == claim) {
            selectionManager.destroySelection(player);
        }

        userManager.getUser(claim.owner()).ifPresent(userManager::calculateUsedBlocks);

        boolean main = claim.main() == null;

        if (main) {
            text.send(player, messages.shrunk(), Map.of(
                    "name", claim.name(),
                    "amount", amount + "",
                    "direction", direction(face),
                    "refund", plan.refund() + ""
            ));
        } else {
            text.send(player, messages.subShrunk(), Map.of(
                    "name", claim.name(),
                    "amount", amount + "",
                    "direction", direction(face)
            ));
        }

        if (player.getWorld().getName().equals(claim.region().worldName())) {
            marker.mark(player, claim.region().getLCornerBlocks(), main ? MarkType.CREATE : MarkType.CREATE_SUB, TimeUnit.SECONDS.toMillis(10));
        }
    }

    private Plan plan(Claim claim, BlockFace face, int amount) {
        Messages.Claims messages = messagesHolder.get().claims();

        if (amount <= 0) {
            return failed(messages.expanding().invalidAmount());
        }

        ClaimRegion region = shrunkRegion(claim.region(), face, amount);
        if (region == null) {
            return failed(messages.selecting().selectionTooSmall());
        }

        boolean main = claim.main() == null;

        if (main && claim.subClaims().stream().anyMatch(subClaim -> !region.enclosesRegion(subClaim.region()))) {
            return failed(messages.resizing().subClaimsOutside());
        }

        long refund = main ? claim.region().getSurfaceArea() - region.getSurfaceArea() : 0;

        return new Plan(region, refund, null);
    }

    private @Nullable ClaimRegion shrunkRegion(ClaimRegion current, BlockFace face, int amount) {
        long minX = current.minX();
        long maxX = current.maxX();
        long minZ = current.minZ();
        long maxZ = current.maxZ();

        switch (face) {
            case NORTH -> minZ += amount;
            case SOUTH -> maxZ -= amount;
            case EAST -> maxX -= amount;
            case WEST -> minX += amount;
            default -> {
                return null;
            }
        }

        if (maxX - minX + 1 < MIN_SIDE_LENGTH || maxZ - minZ + 1 < MIN_SIDE_LENGTH) {
            return null;
        }

        return new ClaimRegion(current.worldName(), (int) minX, (int) maxX, (int) minZ, (int) maxZ);
    }

    private Plan failed(String message) {
        return new Plan(null, 0, message);
    }

    private String direction(BlockFace face) {
        String name = face.name().toLowerCase(Locale.ROOT);

        return messagesHolder.get().claims().expanding().directions().getOrDefault(name, name);
    }
}