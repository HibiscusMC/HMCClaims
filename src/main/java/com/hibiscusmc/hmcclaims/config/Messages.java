package com.hibiscusmc.hmcclaims.config;

import com.hibiscusmc.hmcclaims.util.MapUtil;
import lombok.Getter;
import team.hypox.config.core.ConfigValue;
import team.hypox.config.core.annotation.AddedIn;
import team.hypox.config.core.annotation.Config;
import team.hypox.config.core.annotation.Key;
import team.hypox.config.core.annotation.Migration;
import team.hypox.config.core.annotation.Section;

import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Getter
@Config(version = 5)
@SuppressWarnings({"FieldMayBeFinal"})
public class Messages {

    private String prefix = "<b><gradient:#49fc4f:#3ffcb4:#49fc4f>HMCClaims</gradient> <dark_gray>|</dark_gray></b> ";

    @Key("reload")
    private String pluginReload = "<prefix><gray>Plugin reloaded!";

    private String bypassEnabled = "<prefix><gray>Claim bypass <green>enabled</green>. You can build in and manage any claim.";

    private String bypassDisabled = "<prefix><gray>Claim bypass <red>disabled</red>.";

    private Claims claims = new Claims();

    private Commands commands = new Commands();

    private Dialogs dialogs = new Dialogs();

    private Inputs inputs = new Inputs();

    @Migration(2)
    static void toV2(ConfigValue root) {
        root.at("commands", "usage").remove();
        root.at("commands", "invalid-argument").remove();
    }

    @Migration(3)
    static void toV3(ConfigValue root) {
        root.at("claims", "resizing", "enclose-claim-boundaries").remove();
    }

    @Getter
    @Section
    public static class Claims {

        private String disabled = "<prefix><red>Claims are disabled in this world!";

        private String ownedBy = "<prefix><gray>Claim <#d24c9f><name> <gray>is owned by <#d24c9f><owner>";

        private String notClaimed = "<prefix><gray>This land isn't claimed.";

        private String created = "<prefix><gray>The claim <#d24c9f><name> <gray>has been created! Price: <#d24c9f><price>";

        private String resized = "<prefix><gray>The claim <#d24c9f><name> <gray>has been resized! Price: <#d24c9f><price>";

        private String shrunk = "<prefix><gray>The claim <#d24c9f><name> <gray>has been resized! Refunded: <#d24c9f><refund>";

        private String deleted = "<prefix><green>Claim <white><claim_name></white> deleted successfully!";

        private String dontHaveAny = "<prefix><red>You don't have any claims";

        @Key("sub-claim-created")
        private String subCreated = "<prefix><gray>The sub claim <#d24c9f><name> <gray>has been created!";

        @Key("sub-claim-resized")
        private String subResized = "<prefix><gray>The sub claim <#d24c9f><name> <gray>has been resized!";

        private String memberAdded = "<prefix><green>Player <white><player_head> <name></white> <green>added to <white><claim></white>!";

        @Key("member-remove")
        private String memberRemoved = "<prefix><red>Player <white><player_head> <name></white> <red>removed from <white><claim></white>!";

        private String memberAlreadyAdded = "<prefix><red>This player is already in the claim!";

        private String memberAlreadyBanned = "<prefix><red>This player is already banned!";

        private String cantBanMember = "<prefix><red>You can't ban this member!";

        private String playerNotMember = "<prefix><red>This player is not a member of this claim!";

        private String cantRemoveOwner = "<prefix><red>The owner can't be removed from their own claim!";

        private String selfAlreadyOwner = "<prefix><red>You're already the owner of this claim!";

        private String memberAlreadyOwner = "<prefix><red>This member is already the owner of this claim!";

        private String claimTransferred = "<prefix><green>Claim <white><claim></white> transferred to <white><player_head> <name></white>!";

        private String transferTargetOffline = "<prefix><red>Player <white><name></white> must be online to receive a claim!";

        private String transferNotEnoughBlocks = "<prefix><red>Player <white><name></white> doesn't have enough claim blocks for this claim! <gray>Required: <white><required_blocks></white>, <gray>Available: <white><current_blocks>";

        private String memberBanned = "<prefix><green>Player <white><player_head> <name></white> was banned from the claim <white><claim></white>!";

        private String ejectedBanned = "<prefix><red>You were banned from <white><claim></white> and sent out of it.";

        private String ejectedLocked = "<prefix><red>The claim <white><claim></white> is locked, so you were sent out of it.";

        private String claimReceived = "<prefix><green>You received the claim <white><claim></white>!";

        private String invalidClaimName = "<prefix><red>Claim names must be between 2 and 40 characters long!";

        private String invalidRoleName = "<prefix><red>Role names must be between 2 and 40 characters long!";

        private String roleLimitReached = "<prefix><red>This claim can't have more than <max> custom roles!";

        private Permissions permissions = new Permissions();

        private Settings settings = new Settings();

        private Selecting selecting = new Selecting();

        private Resizing resizing = new Resizing();

        private Expanding expanding = new Expanding();

        private Shrinking shrinking = new Shrinking();

        private Approval approval = new Approval();

        private Inspecting inspecting = new Inspecting();

        @Getter
        @Section
        public static class Permissions {

            @Key("block-break")
            private String breakBlock = "<prefix><red>You can't break blocks in this claim.";

            @Key("block-place")
            private String placeBlock = "<prefix><red>You can't place blocks in this claim.";

            @Key("block-interact")
            private String interactBlock = "<prefix><red>You can't interact with blocks in this claim.";

            @Key("entity-interact")
            private String interactEntity = "<prefix><red>You can't interact with entities in this claim.";

            @Key("entity-damage")
            private String damageEntity = "<prefix><red>You can't damage entities in this claim.";

            @Key("item-use")
            private String useItem = "<prefix><red>You can't use items in this claim.";

            @Key("item-pickup")
            private String pickupItem = "<prefix><red>You can't pick up items in this claim.";

            @Key("item-drop")
            private String dropItem = "<prefix><red>You can't drop items in this claim.";

            private String igniteBlock = "<prefix><red>You can't ignite blocks in this claim.";

            private String playerInteract = "<prefix><red>You can't interact with that in this claim.";

            private String useRedstone = "<prefix><red>You can't use redstone in this claim.";

            private String useDoor = "<prefix><red>You can't use doors in this claim.";

            private String useTrapdoor = "<prefix><red>You can't use trapdoors in this claim.";

            private String useLectern = "<prefix><red>You can't use lecterns in this claim.";

            private String takeLecternBook = "<prefix><red>You can't take books from lecterns in this claim.";

            private String putLecternBook = "<prefix><red>You can't place books on lecterns in this claim.";

            private String allowFlight = "<prefix><red>You can't fly in this claim.";

            private String useElytra = "<prefix><red>You can't use elytras in this claim.";

            private String ignoreLocked = "<prefix><red>You can't enter this locked claim.";

            private String useVehicle = "<prefix><red>You can't use vehicles in this claim.";

            private String trampleSoil = "<prefix><red>You can't trample farmland in this claim.";

            private String harvestCrops = "<prefix><red>You can't harvest crops in this claim.";

            private String plantCrops = "<prefix><red>You can't plant crops in this claim.";

            private String useWindCharge = "<prefix><red>You can't use wind charges in this claim.";

            private String memberBanned = "<prefix><red>You're banned from this claim.";
        }

        @Getter
        @Section
        public static class Settings {

            private String joinMessage = "<prefix><gray>[Claim <claim_name>] <white><message>";

            private String leaveMessage = "<prefix><gray>[Claim <claim_name>] <white><message>";

            private String pvpDisabled = "<prefix><red>PvP is disabled in this claim.";
        }

        @Getter
        @Section
        public static class Selecting {

            private String firstSelection = "<prefix><gray>Selected <#d24c9f>first corner <gray>at location <#d24c9f><location><gray>.";

            private String secondSelection = "<prefix><gray>Selected <#d24c9f>second corner <gray>at location <#d24c9f><location><gray>. <#d24c9f>Left-Click <gray>to create your claim!";

            private String selectionRemoved = "<prefix><gray>Your selection has been removed!";

            private String cornerUnselected = "<prefix><gray>Corner at location <#d24c9f><location> <gray>has been unselected.";

            private String mustSelectRegion = "<prefix><red>You must select a region with <#d24c9f>Left-Click<red>!";

            private String mustSelectPoints = "<prefix><red>You must select two points!";

            private String claimOverlaps = "<prefix><red>There's already a claim on this area!";

            private String claimTooClose = "<prefix><red>This claim is too close to another claim! <gray>Keep at least <white><distance></white> blocks away.";

            private String claimTooCloseOffline = "<prefix><red>This claim is too close to another claim! <gray>Its owner must be online to approve it, or keep at least <white><distance></white> blocks away.";

            private String needsApproval = "<prefix><yellow>This is within <distance> blocks of another claim, its owner will have to approve it.";

            private String claimStillTooClose = "<prefix><yellow>Your claim is still closer than <distance> blocks to another claim.";

            private String neighbourClaimTooClose = "<prefix><yellow><player> has a claim within <distance> blocks of your claim <white><claim></white>.";

            private String selectionTooSmall = "<prefix><red>The selected region is too small! <gray>(Should be at least 5x5)";

            @Key("not-enough-claimblocks")
            private String notEnoughClaimBlocks = "<prefix><red>You don't have enough claim blocks! <gray>Required: <white><required_blocks></white>, <gray>Current: <white><current_blocks>";

            private String landAlreadyClaimed = "<prefix><red>Someone already claimed this land!";

            private String resizingWrongClaim = "<prefix><red>You are not resizing this claim!";

            private String claimWithinSub = "<prefix><red>Can't create a claim within a sub claim";

            private String subOutsideBoundaries = "<prefix><red>Sub claim can't be outside of main claim boundaries";
        }

        @Getter
        @Section
        public static class Expanding {

            private String invalidAmount = "<prefix><red>The amount must be at least 1!";

            private String outsideWorldBorder = "<prefix><red>The claim can't be expanded past the world border!";

            private String unavailable = "<prefix><red>This claim can't be expanded anymore.";

            private String cancelled = "<prefix><gray>Expansion cancelled.";

            private String expanded = "<prefix><gray>The claim <#d24c9f><name> <gray>has been expanded <#d24c9f><amount> <gray>block(s) <#d24c9f><direction><gray>! Price: <#d24c9f><price>";

            private String subExpanded = "<prefix><gray>The sub claim <#d24c9f><name> <gray>has been expanded <#d24c9f><amount> <gray>block(s) <#d24c9f><direction><gray>!";

            private Map<String, String> directions = MapUtil.ordered(
                    "north", "north",
                    "south", "south",
                    "east", "east",
                    "west", "west"
            );
        }

        @Getter
        @Section
        public static class Shrinking {

            private String unavailable = "<prefix><red>This claim can't be shrunk anymore.";

            private String cancelled = "<prefix><gray>Shrinking cancelled.";

            private String shrunk = "<prefix><gray>The claim <#d24c9f><name> <gray>has been shrunk <#d24c9f><amount> <gray>block(s) from the <#d24c9f><direction><gray>! Refunded: <#d24c9f><refund>";

            private String subShrunk = "<prefix><gray>The sub claim <#d24c9f><name> <gray>has been shrunk <#d24c9f><amount> <gray>block(s) from the <#d24c9f><direction><gray>!";
        }

        @Getter
        @Section
        public static class Approval {

            private String request = """
                    <prefix><gray><white><player></white> wants to claim land within <white><distance></white> blocks of your claim <white><claim></white>.
                    <approve> <deny> <gray>or type <white>/claim approve <player>""";

            private String approveButton = "<green>[Approve]";

            private String denyButton = "<red>[Deny]";

            private String requested = "<prefix><gray>Waiting for the owners of the nearby claims to approve... <white>(<seconds>s)";

            private String alreadyPending = "<prefix><red>You're already waiting for an approval!";

            private String approved = "<prefix><green>You approved the claim of <white><player></white>.";

            private String denied = "<prefix><gray>You denied the claim of <white><player></white>.";

            private String requestDenied = "<prefix><red><white><player></white> denied your claim.";

            private String expired = "<prefix><red>Your claim wasn't approved in time.";

            private String notFound = "<prefix><red><white><player></white> isn't waiting for your approval.";

            private String unavailable = "<prefix><red>Your claim can't be placed anymore, please try again.";

            private String allowed = "<prefix><green><white><player></white> can now claim near your claims without asking you.";

            private String allowedByOwner = "<prefix><green><white><player></white> now lets you claim near their claims without asking.";

            private String disallowed = "<prefix><gray><white><player></white> has to ask you again to claim near your claims.";

            private String alreadyAllowed = "<prefix><red><white><player></white> can already claim near your claims!";

            private String notAllowed = "<prefix><red>This player isn't on your allowed list!";

            private String cantAllowSelf = "<prefix><red>You can already claim near your own claims!";

            private String noAllowedPlayers = "<prefix><gray>You haven't allowed anyone to claim near your claims.";

            private String allowedHeader = "<prefix><gray>Players allowed to claim near your claims <dark_gray>(<gray><amount><dark_gray>) <gray>page <white><page>/<pages>";

            private String allowedEntry = "<dark_gray><b>»</b> <white><player>";
        }

        @Getter
        @Section
        public static class Inspecting {

            private String nearbyHeader = "<prefix><gray>Nearby claims whose owners would have to approve a claim here: <#d24c9f><amount>";

            private String nearbyEntry = "<dark_gray><b>»</b> <#d24c9f><name> <gray>owned by <#d24c9f><owner><gray>, <#d24c9f><distance> <gray>blocks away <dark_gray>(<gray><direction><dark_gray>)";

            private String nearbyMore = "<dark_gray><b>»</b> <gray>And <#d24c9f><amount> <gray>more.";

            private String noNearbyClaims = "<prefix><gray>There are no other claims close enough to need an approval here.";

            private Map<String, String> directions = new MapUtil<String, String>(new LinkedHashMap<>())
                    .add("north", "north")
                    .add("north-east", "north east")
                    .add("east", "east")
                    .add("south-east", "south east")
                    .add("south", "south")
                    .add("south-west", "south west")
                    .add("west", "west")
                    .add("north-west", "north west")
                    .add("here", "here")
                    .build();
        }

        @Getter
        @Section
        public static class Resizing {

            private String selectACorner = "<prefix><red>You should select a corner";

            private String subClaimsOutside = "<prefix><red>The new region must contain every sub claim of this claim!";

            private String withinMainClaim = "<prefix><red>The new region must be inside of the main claim boundaries!";

            private String subWithinSub = "<prefix><red>There's already a sub claim here!";

            private String grabClaimTool = "<prefix><gray>Hold your <#d24c9f>claim tool <gray>to start resizing <#d24c9f><name><gray>!";

            private String started = "<prefix><gray>Resize mode <green>enabled <gray>for <#d24c9f><name><gray>!";

            private String cancelled = "<prefix><gray>Resize mode <red>disabled<gray>.";

            private String notResizing = "<prefix><red>You're not resizing any claim!";

            private String tutorial = """
                    <prefix><#d24c9f><b>How to resize <name></b>
                    <dark_gray><b>»</b> <gray>Right-Click one of the <white>glowing corners</white> to grab it.
                    <dark_gray><b>»</b> <gray>Right-Click where you want that corner to end up to <white>resize</white> the claim.
                    <dark_gray><b>»</b> <gray>Left-Click any block to <green>save</green> the new size.
                    <dark_gray><b>»</b> <gray>Sneak or click <click:run_command:'/claim cancelresize'><hover:show_text:'<red>Click to leave resize mode'><red>[Cancel]</red></hover></click> <gray>to leave resize mode.""";

            private Title title = new Title();

            private ActionBar actionBar = new ActionBar();

            @Getter
            @Section
            public static class Title {

                private boolean enabled = true;

                private String title = "<#ff8000><b>RESIZE MODE";

                private String subtitle = "<white>Right-Click <gray>to resize <dark_gray>| <white>Left-Click <gray>to save <dark_gray>| <#ff0000>Sneak <red>to cancel";
            }

            @Getter
            @Section
            public static class ActionBar {

                private boolean enabled = false;

                private String text = "<white>Right-Click <gray>to resize <dark_gray>| <white>Left-Click <gray>to save <dark_gray>| <#ff0000>Sneak <red>to cancel";
            }
        }
    }

    @Getter
    @Section
    public static class Commands {

        private String noPermission = "<prefix><red>No permissions.";

        private String missingPlayer = "<prefix><red>You need to specify a player!";

        private String playerNotFound = "<prefix><red>Player not found";

        private String notYourClaim = "<prefix><red>This is not your claim!";

        private String notInClaim = "<prefix><red>You're not standing in a claim!";

        private Map<String, String> framework = new HashMap<>();

        private ClaimBlocks claimBlocks = new ClaimBlocks();

        private ClaimCommands claim = new ClaimCommands();

        private Admin admin = new Admin();

        @Getter
        @Section
        public static class ClaimCommands {

            private String summary = """
                    <prefix><gray>Claim <#d24c9f><name>

                    <dark_gray><b>»</b> <gray>Owner: <white><owner>
                    <dark_gray><b>»</b> <gray>Size: <white><total_x>x<total_z>
                    <dark_gray><b>»</b> <gray>Members: <white><member_count>
                    <dark_gray><b>»</b> <gray>Locked: <white><locked>
                    <dark_gray><b>»</b> <gray>Created: <white><creation_date>""";

            private String helpHeader = "<prefix><gray>Claim commands:";

            private String helpLine = "<dark_gray><b>»</b> <#d24c9f>/claim <usage> <dark_gray>- <gray><description>";

            @AddedIn(version = 4, values = {"rename", "transfer", "shrink", "trusted"})
            @AddedIn(version = 5, values = {"allow", "disallow", "allowed"})
            private Map<String, HelpEntry> help = new MapUtil<String, HelpEntry>(new LinkedHashMap<>())
                    .add("info", new HelpEntry("info", "Manage or look up this claim"))
                    .add("show", new HelpEntry("show", "Show the corners of this claim"))
                    .add("add", new HelpEntry("add <player>", "Add a member"))
                    .add("remove", new HelpEntry("remove <player>", "Remove a member"))
                    .add("ban", new HelpEntry("ban <player>", "Ban a player"))
                    .add("unban", new HelpEntry("unban <player>", "Unban a player"))
                    .add("kick", new HelpEntry("kick <player>", "Send a player out of this claim"))
                    .add("leave", new HelpEntry("leave", "Leave this claim"))
                    .add("lock", new HelpEntry("lock", "Lock this claim"))
                    .add("unlock", new HelpEntry("unlock", "Unlock this claim"))
                    .add("expand", new HelpEntry("expand <amount>", "Expand towards where you're looking"))
                    .add("delete", new HelpEntry("delete", "Delete this claim"))
                    .add("rename", new HelpEntry("rename <name>", "Rename this claim"))
                    .add("transfer", new HelpEntry("transfer <player>", "Give this claim to another player"))
                    .add("shrink", new HelpEntry("shrink <amount>", "Shrink from the side you're looking at"))
                    .add("trusted", new HelpEntry("trusted [page]", "List the claims you're trusted in"))
                    .add("allow", new HelpEntry("allow <player>", "Let a player claim near your claims without asking"))
                    .add("disallow", new HelpEntry("disallow <player>", "Make a player ask again to claim near your claims"))
                    .add("allowed", new HelpEntry("allowed [page]", "List the players allowed to claim near your claims"))
                    .add("help", new HelpEntry("help", "Show this list"))
                    .build();

            private String renamed = "<prefix><gray>The claim is now called <white><claim></white>.";

            private String transferPrompt = "<prefix><red>This will transfer the claim <white><claim></white> to <white><name></white>. You can't undo this yourself. <confirm>\n<gray><command>";

            private String noTrustedClaims = "<prefix><gray>You're not trusted in any claim.";

            private String trustedHeader = "<prefix><gray>Claims you're trusted in <dark_gray>(<gray><amount><dark_gray>) <gray>page <white><page>/<pages>";

            private String trustedEntry = "<dark_gray><b>»</b> <#d24c9f><name> <gray>owned by <white><owner> <dark_gray>| <gray><world> <white><x>, <z>";

            private String cantLeaveOwnClaim = "<prefix><red>You can't leave your own claim!";

            private String notAMember = "<prefix><red>You're not a member of this claim!";

            private String left = "<prefix><gray>You left <white><claim></white>.";

            private String playerNotBanned = "<prefix><red>This player isn't banned from this claim!";

            private String memberUnbanned = "<prefix><green>Player <white><name></white> was unbanned from the claim <white><claim></white>!";

            private String kickTargetOutside = "<prefix><red>Player <white><name></white> isn't inside this claim!";

            private String cantKick = "<prefix><red>You can't kick this player!";

            private String kicked = "<prefix><green>Player <white><name></white> was sent out of <white><claim></white>.";

            private String kickedFromClaim = "<prefix><red>You were kicked out of <white><claim></white>.";

            private String locked = "<prefix><gray>The claim <white><claim></white> is now <red>locked</red>.";

            private String unlocked = "<prefix><gray>The claim <white><claim></white> is now <green>unlocked</green>.";

            private String alreadyLocked = "<prefix><red>The claim <white><claim></white> is already locked!";

            private String alreadyUnlocked = "<prefix><red>The claim <white><claim></white> is already unlocked!";
        }

        @Getter
        @Section
        public static class HelpEntry {

            private String usage = "command";

            private String description = "Command description";

            public HelpEntry() {
            }

            public HelpEntry(String usage, String description) {
                this.usage = usage;
                this.description = description;
            }
        }

        @Getter
        @Section
        public static class Admin {

            private String claimNotFound = "<prefix><red>Claim not found! <gray>Use its full id or at least 8 characters of it.";

            private String mustSpecifyClaim = "<prefix><red>You need to specify a claim!";

            private String claimNotOwned = "<prefix><red>That claim doesn't belong to <white><name></white>!";

            private String noClaims = "<prefix><red>Player <white><name></white> doesn't have any claims.";

            private String lookupFailed = "<prefix><red>Couldn't look up <white><name></white>. See console for more information.";

            private String listHeader = "<prefix><gray>Claims of <white><name></white> <dark_gray>(<gray><amount><dark_gray>) <gray>page <white><page>/<pages>";

            private String listEntry = "<dark_gray><b>»</b> <#d24c9f><name> <dark_gray>(<gray><short_id><dark_gray>) <gray><world> <white><x>, <z> <dark_gray>| <white><total_x>x<total_z> <dark_gray>| <gray>Sub claims: <white><total_sub_claims> <info> <tp>";

            private String infoButton = "<aqua>[Info]";

            private String teleportButton = "<green>[TP]";

            private String previousPageButton = "<yellow>[Previous]";

            private String nextPageButton = "<yellow>[Next]";

            private String pageButtons = "<previous> <next>";

            private String details = """
                    <prefix><gray>Claim <#d24c9f><name>

                    <dark_gray><b>»</b> <gray>Id: <white><claim_id>
                    <dark_gray><b>»</b> <gray>Owner: <white><owner>
                    <dark_gray><b>»</b> <gray>Last online: <white><last_online>
                    <dark_gray><b>»</b> <gray>World: <white><world>
                    <dark_gray><b>»</b> <gray>Corners: <white><min_x>, <min_z> <gray>to <white><max_x>, <max_z>
                    <dark_gray><b>»</b> <gray>Size: <white><total_x>x<total_z>
                    <dark_gray><b>»</b> <gray>Members: <white><member_count>
                    <dark_gray><b>»</b> <gray>Banned: <white><banned_count>
                    <dark_gray><b>»</b> <gray>Sub claims: <white><total_sub_claims>
                    <dark_gray><b>»</b> <gray>Locked: <white><locked>
                    <dark_gray><b>»</b> <gray>Created: <white><creation_date>""";

            private String copyTooltip = "<gray>Click to copy";

            private String ownerOnline = "online now";

            private String ownerUnknown = "unknown";

            private String worldNotLoaded = "<prefix><red>The world <white><world></white> isn't loaded!";

            private String teleported = "<prefix><gray>Teleported to <white><claim></white>.";

            private String teleportFailed = "<prefix><red>Couldn't teleport you to that claim.";

            private String deletePrompt = "<prefix><red>This will delete the claim <white><claim></white> of <white><name></white>. <confirm>\n<gray><command>";

            private String deleteAllPrompt = "<prefix><red>This will delete all <white><amount></white> main claims of <white><name></white> and their sub claims. <confirm>\n<gray><command>";

            private String confirmButton = "<dark_red>[Confirm]";

            private String invalidDays = "<prefix><red>The amount of days must be at least 1!";

            private String inactiveLookupFailed = "<prefix><red>Couldn't look up the inactive players. See console for more information.";

            private String noInactiveOwners = "<prefix><gray>No claim owner has been offline for more than <white><days></white> days.";

            private String inactiveHeader = "<prefix><gray>Owners offline for more than <white><days></white> days <dark_gray>(<gray><amount><dark_gray>) <gray>page <white><page>/<pages>";

            private String inactiveEntry = "<dark_gray><b>»</b> <#d24c9f><name> <dark_gray>| <gray>Last online: <white><last_online> <dark_gray>| <gray>Claims: <white><amount> <claims>";

            private String claimsButton = "<aqua>[Claims]";

            private String allDeleted = "<prefix><green>Deleted <white><amount></white> claims of <white><name></white>.";
        }

        @Getter
        @Section
        public static class ClaimBlocks {

            private String summary = """
                    <prefix><gray><white><player_name></white>'s claim blocks breakdown:
                    
                    <dark_gray><b>»</b> <gray>Starting Blocks: <white><starting_blocks>
                    <dark_gray><b>»</b> <gray>Obtained Blocks: <white><obtained_blocks>
                    <dark_gray><b>»</b> <gray>Total Blocks: <white><total_blocks>
                    
                    <dark_gray><b>»</b> <gray>Used Blocks: <white><used_blocks>
                    <dark_gray><b>»</b> <gray>Available Blocks: <white><available_blocks>""";

            private String setAmount = "<prefix><gray>You set <white><amount></white> claim blocks to <white><name></white>!";

            private String invalid = "<prefix><red>Invalid amount of claim blocks!";

            private String addAmount = "<prefix><gray>You added <white><amount></white> claim blocks to <white><name></white>!\n<gray>New amount: <white><new_amount>";

            private String removeAmount = "<prefix><gray>You removed <white><amount></white> claim blocks from <white><name></white>!\n<gray>New amount: <white><new_amount>";

            private String purchased = "<prefix><gray>You bought <white><amount></white> claim blocks for <white><cost></white>!\n<gray>New amount: <white><new_amount>";

            private String purchaseDisabled = "<prefix><red>Claim blocks can't be bought on this server.";

            private String purchaseOutOfRange = "<prefix><red>You can only buy between <white><min></white> and <white><max></white> claim blocks at once!";

            private String notEnoughMoney = "<prefix><red>You don't have enough money! <gray>Cost: <white><cost></white>, <gray>Balance: <white><balance>";

            private String purchaseFailed = "<prefix><red>The purchase couldn't be completed. Please try again later.";

            private String limitReached = "<prefix><red>That would go over the limit of <white><max></white> claim blocks!";
        }
    }

    @Getter
    @Section
    public static class Dialogs {

        private Search search = new Search();

        private SingleInput renameClaim = new SingleInput(
                "Rename Your Claim", "Input the new name",
                MapUtil.ordered(
                        "submit", new Button(
                                "Confirm", "Click to rename your claim"
                        ),
                        "cancel", new Button(
                                "Cancel", "Click to cancel"
                        )
                )
        );

        private SingleInput renameRole = new SingleInput(
                "Rename | <role_name>", "Input the new name",
                MapUtil.ordered(
                        "submit", new Button(
                                "Confirm", "Click to rename role"
                        ),
                        "cancel", new Button(
                                "Cancel", "Click to cancel"
                        )
                )
        );

        private SingleInput setting = new SingleInput(
                "Change Setting | <claim_name>", "<setting_name>",
                MapUtil.ordered(
                        "submit", new Button(
                                "Confirm", "Click to change setting"
                        ),
                        "cancel", new Button(
                                "Cancel", "Click to cancel"
                        )
                )
        );

        private SingleInput createRole = new SingleInput(
                "Create New Role", "Role Name",
                MapUtil.ordered(
                        "submit", new Button(
                                "Confirm", "Click to create role"
                        ),
                        "cancel", new Button(
                                "Cancel", "Click to cancel"
                        )
                )
        );

        private Confirm confirm = new Confirm();

        private ExpandClaim expandClaim = new ExpandClaim();

        private ShrinkClaim shrinkClaim = new ShrinkClaim();

        @Getter
        @Section
        public static class Confirm {

            private String title = "Change <permission>";

            private Map<String, Button> buttons = MapUtil.ordered(
                    "confirm", new Button(
                            "Confirm", "Click to apply the change"
                    ),
                    "cancel", new Button(
                            "Cancel", "Click to keep things as they are"
                    )
            );
        }

        @Getter
        @Section
        public static class ExpandClaim {

            private String title = "Expand <claim_name>";

            private List<String> body = List.of(
                    "<gray>Expand <white><claim_name></white> by <white><amount></white> blocks to the <white><direction></white>?",
                    "",
                    "<gray>New size: <white><width>x<length>",
                    "<gray>Price: <white><price></white> claim blocks <dark_gray>(<remaining_blocks> left after)"
            );

            private Map<String, Button> buttons = MapUtil.ordered(
                    "confirm", new Button(
                            "Expand", "Click to expand the claim"
                    ),
                    "cancel", new Button(
                            "Cancel", "Click to keep the claim as it is"
                    )
            );
        }

        @Getter
        @Section
        public static class ShrinkClaim {

            private String title = "Shrink <claim_name>";

            private List<String> body = List.of(
                    "<gray>Shrink <white><claim_name></white> by <white><amount></white> blocks from the <white><direction></white>?",
                    "",
                    "<gray>New size: <white><width>x<length>",
                    "<gray>Refund: <white><refund></white> claim blocks"
            );

            private Map<String, Button> buttons = MapUtil.ordered(
                    "confirm", new Button(
                            "Shrink", "Click to shrink the claim"
                    ),
                    "cancel", new Button(
                            "Cancel", "Click to keep the claim as it is"
                    )
            );
        }

        @Getter
        @Section
        public static class Search {

            private String title = "Search";

            private String query = "Query";

            private String optionTitle = "Search by";

            private Map<String, String> options = MapUtil.ordered(
                    "name", "Claim Name",
                    "id", "Claim Id",
                    "main", "Main Claim Name",
                    "member", "Member Name"
            );

            private Map<String, Button> buttons = MapUtil.ordered(
                    "submit", new Button(
                            "Search", "Click to search"
                    ),
                    "cancel", new Button(
                            "Cancel", "Click to cancel"
                    )
            );
        }

        @Getter
        @Section
        public static class SingleInput {

            private String title;

            private String input;

            private Map<String, Button> buttons;

            public SingleInput(String title, String input, Map<String, Button> buttons) {
                this.title = title;
                this.input = input;
                this.buttons = buttons;
            }

            public SingleInput() {
            }
        }

        @Getter
        @Section
        public static class Button {

            private String label = "Button Label";

            private String tooltip = "Button Tooltip";

            public Button() {
            }

            public Button(String label, String tooltip) {
                this.label = label;
                this.tooltip = tooltip;
            }
        }

        @Getter
        @Section
        public static class InputBased {

        }
    }

    @Getter
    @Section
    public static class Inputs {

        private String cancelled = "<prefix><red>Input cancelled.";

        private Title title = new Title();

        private ActionBar actionBar = new ActionBar();

        @Getter
        @Section
        public static class Title {

            private boolean enabled = true;

            private String title = "<yellow>Enter Input";

            private String subtitle = "<green>Type in chat <gray>• <#ff0000>Sneak <red>to cancel";
        }

        @Getter
        @Section
        public static class ActionBar {

            private boolean enabled = true;

            private String text = "<green>Type in chat <gray>• <#ff0000>Sneak <red>to cancel";
        }
    }
}