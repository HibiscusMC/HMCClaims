package com.hibiscusmc.hmcclaims.form.impl;

import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.NeighbourAllowlist;
import com.hibiscusmc.hmcclaims.claim.NeighbourPermits;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.config.form.AllowedNeighbourListFormConfig;
import com.hibiscusmc.hmcclaims.config.form.FormTemplate;
import com.hibiscusmc.hmcclaims.form.BaseForm;
import com.hibiscusmc.hmcclaims.form.FormImages;
import com.hibiscusmc.hmcclaims.form.FormRegistry;
import com.hibiscusmc.hmcclaims.form.FormService;
import com.hibiscusmc.hmcclaims.form.FormText;
import com.hibiscusmc.hmcclaims.form.SharedContext;
import com.hibiscusmc.hmcclaims.form.input.FormInputs;
import com.hibiscusmc.hmcclaims.form.spec.SimpleFormSpec;
import com.hibiscusmc.hmcclaims.gui.GuiMetadata;
import com.hibiscusmc.hmcclaims.gui.impl.MenuGuard;
import com.hibiscusmc.hmcclaims.util.SchedulerUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;

import java.util.List;
import java.util.Map;

@Singleton
public class AllowedNeighbourListForm implements BaseForm {

    private final static String STATE_KEY = "claim-allowed";

    @Inject
    private ConfigHolder<AllowedNeighbourListFormConfig> configHolder;
    @Inject
    private MenuGuard guard;
    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private FormRegistry forms;
    @Inject
    private FormService formService;
    @Inject
    private FormInputs inputs;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private NeighbourAllowlist neighbourAllowlist;

    @Inject
    private NeighbourPermits neighbourPermits;

    @Inject
    private TextUtil text;

    private AllowedNeighbourListFormConfig config;

    @Override
    public void loadConfig() {
        AllowedNeighbourListFormConfig loaded = configHolder.get();
        if (loaded == null) {
            throw new NullPointerException("Config is not initialized yet!");
        }

        config = loaded;
    }

    @Override
    public void send(@NotNull Player player, @NotNull GuiMetadata metadata) {
        if (!guard.isOwner(player, metadata.claim())) {
            text.send(player, messagesHolder.get().commands().notYourClaim());
            return;
        }

        render(player, metadata);
    }

    private void render(@NotNull Player player, @NotNull GuiMetadata metadata) {
        Claim claim = metadata.claim();

        scheduler.scheduleAsync(() -> {
            State state = formService.state(player, STATE_KEY, State::new);

            List<AllowedNeighbour> all = neighbourAllowlist.listAllowedNeighbours(claim.owner());

            int limit = state.showAll ? -1 : config.maxEntries();
            boolean truncated = limit >= 0 && all.size() > limit;
            List<AllowedNeighbour> shown = truncated ? all.subList(0, limit) : all;

            scheduler.schedule(() -> {
                SharedContext context = new SharedContext(
                        player, metadata, AllowedNeighbourListForm.class, formService, forms, () -> render(player, metadata)
                ).navigation(config.nav())
                        .extraButtons(config.extraButtons())
                        .backButton(config.backButton());

                SimpleFormSpec.Builder builder = SimpleFormSpec.builder()
                        .title(FormText.line(config.title().text(), player, Map.of(
                                "claim_name", FormText.shorten(claim.name(), config.title().maxLength())
                        )))
                        .content(FormText.block(
                                all.isEmpty() ? config.emptyContent() : config.content(), player, Map.of(
                                        "total", String.valueOf(all.size()),
                                        "shown", String.valueOf(shown.size())
                                )
                        ));

                for (String section : config.order()) {
                    switch (section) {
                        case "allow-player" -> builder.button(
                                FormText.line(config.allowPlayerButton().text(), player),
                                context.image(config.allowPlayerButton().image(), null),
                                () -> allowPlayer(player, metadata)
                        );

                        case "allowed" -> {
                            shown.forEach(neighbour -> builder.button(navigating(
                                    FormText.block(config.allowedEntry().text(), player, neighbourPlaceholders(neighbour)),
                                    FormImages.resolvePlayer(
                                            config.allowedEntry().image(), neighbour.playerName(),
                                            neighbour.playerId().toString(), Material.PLAYER_HEAD,
                                            formService.materialImageFallback()
                                    ),
                                    context,
                                    () -> openActions(player, metadata, neighbour)
                            )));

                            if (truncated) {
                                builder.button(
                                        FormText.line(config.moreButton().text(), player, Map.of(
                                                "remaining", String.valueOf(all.size() - shown.size())
                                        )),
                                        context.image(config.moreButton().image(), null),
                                        () -> {
                                            state.showAll = true;
                                            render(player, metadata);
                                        }
                                );
                            }
                        }

                        default -> renderShared(section, builder, context);
                    }
                }

                formService.send(player, builder.build());
            });
        });
    }

    private void openActions(@NotNull Player player, @NotNull GuiMetadata metadata, @NotNull AllowedNeighbour neighbour) {
        FormTemplate.SubForm actions = config.allowedActions();
        Map<String, String> data = neighbourPlaceholders(neighbour);
        Runnable reopen = () -> openActions(player, metadata, neighbour);

        SimpleFormSpec.Builder builder = SimpleFormSpec.builder()
                .title(FormText.line(actions.title().text(), player, Map.of(
                        "name", FormText.shorten(neighbour.playerName(), actions.title().maxLength())
                )))
                .content(FormText.block(actions.content(), player, data));

        for (Map.Entry<String, FormTemplate.Button> entry : ordered(actions.buttons(), "remove").entrySet()) {
            FormTemplate.Button button = entry.getValue();
            String label = FormText.line(button.text(), player, data);

            switch (entry.getKey()) {
                case "remove" -> builder.button(label, image(button.image(), formService), () -> {
                    if (!guard.isOwner(player, metadata.claim())) {
                        guard.deny(player);
                        return;
                    }

                    neighbourPermits.disallowPlayer(player, neighbour);

                    formService.back(player);
                });

                case "back" ->
                        builder.button(label, image(button.image(), formService), () -> formService.back(player));

                default -> builder.button(label, image(button.image(), formService), reopen);
            }
        }

        formService.send(player, builder.build());
    }

    private void allowPlayer(@NotNull Player player, @NotNull GuiMetadata metadata) {
        Claim claim = metadata.claim();
        Runnable reopen = () -> render(player, metadata);

        if (!guard.isOwner(player, claim)) {
            guard.deny(player);
            return;
        }

        inputs.promptPlayer(
                player, inputs.config().allowPlayer(), Map.of("claim_name", claim.name()),
                target -> {
                    if (!guard.isOwner(player, claim)) {
                        guard.deny(player);
                        return;
                    }

                    neighbourPermits.allowPlayer(player, claim.owner(), target);

                    reopen.run();
                },
                reopen
        );
    }

    private static final class State {

        private boolean showAll;
    }

    @NotNull
    private Map<String, String> neighbourPlaceholders(@NotNull AllowedNeighbour neighbour) {
        return Map.of("name", neighbour.playerName());
    }
}