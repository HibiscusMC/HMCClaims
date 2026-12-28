package com.hibiscusmc.hmcclaims.config.form;

import com.hibiscusmc.hmcclaims.util.MapUtil;
import lombok.Getter;
import team.hypox.config.core.annotation.Comment;
import team.hypox.config.core.annotation.Config;

import java.util.List;
import java.util.Map;

@Getter
@Config
@SuppressWarnings({"FieldMayBeFinal"})
public class AllowedNeighbourListFormConfig extends FormTemplate {

    private Title title = new Title("Allowed | <claim_name>", 17);

    private List<String> content = List.of(
            "<gray>Allowed players: <white><total>"
    );

    private List<String> emptyContent = List.of(
            "<gray>Nobody can claim near your claims without asking."
    );

    @Comment("Maximum entries listed at once. Set to -1 for no limit.")
    private int maxEntries = 100;

    private Button moreButton = new Button("<dark_gray>Show more...");

    private Entry allowedEntry = new Entry(
            List.of("<name>"),
            new Image()
    );

    @Comment("Opened when an allowed player is tapped")
    private SubForm allowedActions = new SubForm(
            new Title("<name>", 28),
            List.of(
                    "<gray>Can claim near your claims without asking."
            ),
            MapUtil.ordered(
                    "remove", new Button("<red>Remove", Image.path("textures/ui/redX1")),
                    "back", new Button("Back", Image.path("textures/ui/arrow_left"))
            )
    );

    private Button allowPlayerButton = new Button("Allow a player", Image.path("textures/ui/FriendsIcon"));

    private Navigation nav = new Navigation();

    private Button backButton = new Button("Back", Image.path("textures/ui/arrow_left"));

    private Map<String, ActionButton> extraButtons = MapUtil.ordered(
            "example-button", new ActionButton("Example Button")
    );

    @Comment(ORDER_DESCRIPTION)
    private List<String> order = List.of(
            "allow-player",
            "allowed",
            "extra:example-button",
            "nav",
            "back"
    );
}