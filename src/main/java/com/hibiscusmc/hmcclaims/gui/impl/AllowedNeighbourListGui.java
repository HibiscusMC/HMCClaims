package com.hibiscusmc.hmcclaims.gui.impl;

import com.hibiscusmc.hmcclaims.claim.AllowedNeighbour;
import com.hibiscusmc.hmcclaims.claim.Claim;
import com.hibiscusmc.hmcclaims.claim.NeighbourAllowlist;
import com.hibiscusmc.hmcclaims.claim.NeighbourPermits;
import com.hibiscusmc.hmcclaims.config.Messages;
import com.hibiscusmc.hmcclaims.config.gui.AllowedNeighbourListConfig;
import com.hibiscusmc.hmcclaims.config.gui.GuiTemplate;
import com.hibiscusmc.hmcclaims.gui.Action;
import com.hibiscusmc.hmcclaims.gui.BaseGui;
import com.hibiscusmc.hmcclaims.gui.GuiMetadata;
import com.hibiscusmc.hmcclaims.gui.GuiRegistry;
import com.hibiscusmc.hmcclaims.input.Input;
import com.hibiscusmc.hmcclaims.input.InputManager;
import com.hibiscusmc.hmcclaims.util.ItemUtil;
import com.hibiscusmc.hmcclaims.util.RangeUtil;
import com.hibiscusmc.hmcclaims.util.SchedulerUtil;
import com.hibiscusmc.hmcclaims.util.TextUtil;
import it.unimi.dsi.fastutil.chars.CharArrayList;
import it.unimi.dsi.fastutil.chars.CharList;
import net.minecraft.server.players.NameAndId;
import org.bukkit.entity.Player;
import org.bukkit.inventory.ItemStack;
import org.jetbrains.annotations.NotNull;
import team.hypox.config.core.ConfigHolder;
import team.unnamed.inject.Inject;
import team.unnamed.inject.Singleton;
import xyz.xenondevs.invui.gui.Gui;
import xyz.xenondevs.invui.gui.Markers;
import xyz.xenondevs.invui.gui.PagedGui;
import xyz.xenondevs.invui.item.BoundItem;
import xyz.xenondevs.invui.item.Item;
import xyz.xenondevs.invui.item.ItemBuilder;
import xyz.xenondevs.invui.item.ItemWrapper;
import xyz.xenondevs.invui.util.TriConsumer;
import xyz.xenondevs.invui.window.Window;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.atomic.AtomicReference;

@Singleton
public class AllowedNeighbourListGui extends ClaimListGui {

    @Inject
    private ConfigHolder<AllowedNeighbourListConfig> configHolder;
    @Inject
    private MenuGuard guard;
    @Inject
    private ConfigHolder<Messages> messagesHolder;

    @Inject
    private GuiRegistry guis;

    @Inject
    private InputManager inputManager;

    @Inject
    private SchedulerUtil scheduler;

    @Inject
    private NeighbourAllowlist neighbourAllowlist;

    @Inject
    private NeighbourPermits neighbourPermits;

    @Inject
    private TextUtil text;

    private final List<Integer> slots = new ArrayList<>();
    private GuiTemplate.GuiTitle title;
    private int rows = 1;

    private GuiTemplate.GuiScreenType screenType;

    private GuiTemplate.DynamicIcon memberIcon;

    private GuiTemplate.SimpleIcon allowPlayerIcon;

    private GuiTemplate.SimpleIcon previousPage;
    private GuiTemplate.SimpleIcon nextPage;

    private GuiTemplate.SimpleIcon backIcon;

    private Map<String, GuiTemplate.SimpleIcon> tabs;

    private List<GuiTemplate.Icon> icons;

    @Override
    public void loadConfig() {
        AllowedNeighbourListConfig config = configHolder.get();

        if (config == null) {
            throw new NullPointerException("Config is not initialized yet!");
        }

        title = config.title();
        rows = config.rows();

        memberIcon = config.memberIcon();

        allowPlayerIcon = config.allowPlayerIcon();

        previousPage = config.pages().get("previous-page");
        nextPage = config.pages().get("next-page");

        backIcon = config.backIcon();

        tabs = config.tabs();

        icons = config.extraIcons().values().stream().toList();

        slots.clear();
        for (RangeUtil range : config.validSlots()) {
            for (int slot : range.all()) {
                slots.add(slot);
            }
        }

        screenType = config.screenType();
        if (screenType == GuiTemplate.GuiScreenType.FULL) {
            super.loadConfig(config.lowerGui());
        }
    }

    @Override
    public void open(@NotNull Player player, @NotNull GuiMetadata metadata) {
        Claim claim = metadata.claim();

        if (!guard.isOwner(player, claim)) {
            text.send(player, messagesHolder.get().commands().notYourClaim());
            return;
        }

        scheduler.scheduleAsync(() -> {
            PagedGui.Builder<Item> pagedGui = PagedGui.itemsBuilder();
            CharList structure = new CharArrayList();
            for (int i = 0; i < rows * 9; i++) {
                structure.add('#');
            }

            Map<Integer, GuiTemplate.Icon> mappedIcons = new HashMap<>();
            for (GuiTemplate.Icon icon : icons) {
                int codePoint = FIRST_SAFE_CHAR + icons.indexOf(icon);

                structure.set(icon.slot(), (char) codePoint);
                mappedIcons.put(codePoint, icon);
            }

            structure.set(previousPage.slot(), '(');
            structure.set(nextPage.slot(), ')');
            structure.set(allowPlayerIcon.slot(), '+');

            if (isValidIcon(backIcon)) {
                structure.set(backIcon.slot(), '$');
            }

            for (int slot : slots) {
                structure.set(slot, '-');
            }

            Class<? extends BaseGui> currentClass = getClass();
            TriConsumer<Gui.Builder<?, ?>, GuiRegistry, Player> tabsBuilder = buildTabs(
                    structure, currentClass, claim, metadata,
                    tabs
            );

            String[] structureArray = new String[rows];
            for (int r = 0; r < rows; r++) {
                CharList rowList = structure.subList(r * 9, (r + 1) * 9);

                structureArray[r] = new String(rowList.toCharArray());
            }

            pagedGui.setStructure(structureArray);

            tabsBuilder.accept(pagedGui, guis, player);

            for (Map.Entry<Integer, GuiTemplate.Icon> entry : mappedIcons.entrySet()) {
                GuiTemplate.Icon icon = entry.getValue();

                pagedGui.addIngredient((char) entry.getKey().intValue(), Item.builder()
                        .setItemProvider(TextUtil.parseItemPlaceholders(icon.item(), player))
                        .addClickHandler(click -> (switch (click.clickType()) {
                            case LEFT -> icon.leftClickActions();
                            case RIGHT -> icon.rightClickActions();
                            default -> List.<Action>of();
                        }).forEach(action -> action.execute(player)))
                        .build());
            }

            pagedGui.addIngredient('(', BoundItem.pagedBuilder()
                    .setItemProvider(new ItemBuilder(TextUtil.parseItemPlaceholders(previousPage.item(), player)))
                    .addClickHandler((item, gui, click) -> gui.setPage(gui.getPage() - 1))
                    .build());
            pagedGui.addIngredient(')', BoundItem.pagedBuilder()
                    .setItemProvider(new ItemBuilder(TextUtil.parseItemPlaceholders(nextPage.item(), player)))
                    .addClickHandler((item, gui, click) -> gui.setPage(gui.getPage() + 1))
                    .build());

            pagedGui.addIngredient('+', buildAllowPlayerIcon(player, claim, metadata));

            if (isValidIcon(backIcon)) {
                pagedGui.addIngredient('$', Item.builder()
                        .setItemProvider(TextUtil.parseItemPlaceholders(backIcon.item(), player))
                        .addClickHandler(click ->
                                guis.get(ClaimManageGui.class)
                                        .open(player, metadata)
                        )
                        .build());
            }

            pagedGui.addIngredient('-', Markers.CONTENT_LIST_SLOT_HORIZONTAL);

            List<Item> neighbourItems = buildNeighbours(claim, metadata);

            Gui lowerGui = metadata.claimsGui() != null ? metadata.claimsGui() : screenType == GuiTemplate.GuiScreenType.FULL ? buildLowerGui(player, metadata) : null;
            if (metadata.claimsGui() == null) {
                metadata.claimsGui(lowerGui);
            }

            PagedGui<Item> upperGui = pagedGui.build();

            upperGui.setContent(neighbourItems);

            scheduler.schedule(() -> {
                Window.Builder.Normal.Split window = Window.builder()
                        .setTitle(TextUtil.parse(title.text(), player, Map.of(
                                "claim_name", parseName(claim.name(), title.maxLength())
                        )))
                        .setFallbackWindow(metadata.previousPage())
                        .setUpperGui(upperGui);

                if (lowerGui != null) {
                    window.setLowerGui(lowerGui);
                }

                window.open(player);
            });
        });
    }

    private List<Item> buildNeighbours(@NotNull Claim claim, @NotNull GuiMetadata metadata) {
        List<Item> items = new ArrayList<>();

        for (AllowedNeighbour neighbour : neighbourAllowlist.listAllowedNeighbours(claim.owner())) {
            Map<String, String> data = Map.of("name", neighbour.playerName());

            ItemStack head = ItemUtil.buildHead(neighbour.playerId(), neighbour.playerName());
            ItemUtil.applyDisplay(head,
                    TextUtil.parseItem(memberIcon.name(), data),
                    TextUtil.parseItemLore(memberIcon.lore(), data)
            );

            items.add(Item.builder()
                    .setItemProvider(player -> new ItemWrapper(TextUtil.parseItemPlaceholders(head, player)))
                    .addClickHandler(click -> {
                        if (!guard.isOwner(click.player(), claim)) {
                            guard.deny(click.player());
                            click.player().closeInventory();
                            return;
                        }

                        neighbourPermits.disallowPlayer(click.player(), neighbour);
                        open(click.player(), metadata);
                    })
                    .build());
        }

        return items;
    }

    private Item buildAllowPlayerIcon(@NotNull Player player, @NotNull Claim claim, @NotNull GuiMetadata metadata) {
        return Item.builder()
                .setItemProvider(TextUtil.parseItemPlaceholders(allowPlayerIcon.item(), player))
                .addClickHandler(click -> {
                    if (!guard.isOwner(player, claim)) {
                        guard.deny(player);
                        return;
                    }

                    Input<?> currentInput = inputManager.fetch(player);

                    if (currentInput != null) {
                        return;
                    }

                    AtomicReference<Runnable> inputRunnable = new AtomicReference<>();

                    inputRunnable.set(() -> {
                        Input<NameAndId> input = inputManager.create(player, NameAndId.class);
                        if (input == null) {
                            return;
                        }

                        player.closeInventory();
                        input.onCancel(() -> {
                                    text.send(player, messagesHolder.get().inputs().cancelled());

                                    open(player, metadata);
                                })
                                .onSubmit((member) -> {
                                    if (!guard.isOwner(player, claim)) {
                                        guard.deny(player);
                                        return;
                                    }

                                    if (!neighbourPermits.allowPlayer(player, claim.owner(), member)) {
                                        scheduler.schedule(() -> inputRunnable.get().run());
                                        return;
                                    }

                                    open(player, metadata);
                                });
                    });

                    inputRunnable.get().run();
                })
                .build();
    }
}