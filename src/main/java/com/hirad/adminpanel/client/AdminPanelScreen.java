package com.hirad.adminpanel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * HIRAD Admin Panel 2.0.
 *
 * The item browser reads the active item registry once and caches lightweight
 * display entries. Only the current page's buttons and item previews are
 * rendered. All commands are submitted through the normal client connection;
 * the integrated/dedicated server remains authoritative for permissions.
 */
public final class AdminPanelScreen extends Screen {
    private static final int OVERLAY_DIM = 0x72030A15;
    private static final int SIDEBAR = 0xE10B192B;
    private static final int HEADER = 0xE812263B;
    private static final int PANEL = 0xD910243B;
    private static final int PANEL_ALT = 0xEE142B45;
    private static final int CONTENT_SURFACE = 0xC90A1728;
    private static final int ACCENT = 0xFF39C9FF;
    private static final int MUTED = 0xFF91A9C4;
    private static final int TEXT = 0xFFEAF5FF;
    private static final Pattern SAFE_TARGET = Pattern.compile("[A-Za-z0-9_@\\[\\]{}=,!:.+\\-]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern SAFE_ITEM = Pattern.compile("[a-zA-Z0-9_.:/-]+");

    private static List<CatalogItem> itemCatalog;

    private final List<NavItem> navItems = List.of(
            new NavItem("OVERVIEW", "Overview"),
            new NavItem("PLAYERS", "Players"),
            new NavItem("GAMEMODE", "Game Mode"),
            new NavItem("WORLD", "World Control"),
            new NavItem("ITEMS", "Items & Gear"),
            new NavItem("MOBS", "Mob Control"),
            new NavItem("EFFECTS", "Effects"),
            new NavItem("COMMANDS", "Command Center")
    );

    private String activePage = "OVERVIEW";
    private String statusText = "Ready. Server permissions are always respected.";
    private String pageTitle = "CONTROL OVERVIEW";
    private String pageSubtitle = "";
    private int pageTop = 108;
    private int sidebarWidth;
    private int hudSafeBottom;
    private int panelBottom;
    private int contentX;
    private int contentWidth;

    private EditBox targetInput;
    private EditBox itemSearch;
    private EditBox amountInput;
    private EditBox commandInput;

    private String searchQuery = "";
    private String itemCategory = "ALL";
    private String selectedItemId = "minecraft:diamond";
    private String amountValue = "64";
    private String selectedItemName = "Diamond";
    private int itemPage;
    private int itemRows = 4;
    private int itemColumns = 4;
    private int itemGridStartY;
    private int itemGridCellWidth;
    private final List<ItemTile> visibleItemTiles = new ArrayList<>();
    private List<CatalogItem> filteredItems = List.of();
    private List<String> onlinePlayerNames = List.of();
    private int playerCycleIndex;

    private String pendingCommand;
    private String pendingTitle;
    private String pendingDescription;

    public AdminPanelScreen() {
        super(Component.literal("HIRAD ADMIN CONTROL PANEL"));
    }

    @Override
    protected void init() {
        clearWidgets();
        sidebarWidth = Math.max(132, Math.min(188, width / 5));
        hudSafeBottom = height < 600 ? 64 : 84;
        panelBottom = Math.max(160, height - hudSafeBottom);
        contentX = sidebarWidth + 24;
        contentWidth = Math.max(260, width - contentX - 28);
        visibleItemTiles.clear();

        if (pendingCommand != null) {
            buildConfirmationWidgets();
            return;
        }

        if ("ITEMS".equals(activePage)) {
            ensureItemCatalog();
            refreshOnlinePlayers();
            updateFilteredItems();
        }

        buildSidebar();
        buildPage();
    }

    private static void ensureItemCatalog() {
        if (itemCatalog != null) return;

        List<CatalogItem> entries = new ArrayList<>();
        for (Item item : BuiltInRegistries.ITEM) {
            if (item == Items.AIR) continue;

            Identifier key = BuiltInRegistries.ITEM.getKey(item);
            if (key == null) continue;

            ItemStack stack = item.getDefaultInstance();
            String id = key.toString();
            entries.add(new CatalogItem(
                    id,
                    stack.getHoverName().getString(),
                    item instanceof BlockItem,
                    stack.getMaxStackSize() > 1,
                    "minecraft".equals(key.getNamespace()),
                    stack
            ));
        }

        entries.sort(Comparator
                .comparing(CatalogItem::name, String.CASE_INSENSITIVE_ORDER)
                .thenComparing(CatalogItem::id));
        itemCatalog = List.copyOf(entries);
    }

    private void refreshOnlinePlayers() {
        List<String> names = new ArrayList<>();
        Minecraft minecraft = Minecraft.getInstance();

        if (minecraft.getConnection() != null) {
            for (PlayerInfo info : minecraft.getConnection().getOnlinePlayers()) {
                String name = info.getProfile().name();
                if (name != null && !name.isBlank() && !names.contains(name)) {
                    names.add(name);
                }
            }
        }

        if (minecraft.player != null) {
            String localName = minecraft.player.getGameProfile().name();
            if (localName != null && !localName.isBlank() && !names.contains(localName)) {
                names.add(localName);
            }
        }

        names.sort(String.CASE_INSENSITIVE_ORDER);
        onlinePlayerNames = List.copyOf(names);
        if (playerCycleIndex >= onlinePlayerNames.size()) playerCycleIndex = 0;
    }

    private void updateFilteredItems() {
        String query = searchQuery.toLowerCase(Locale.ROOT);
        List<CatalogItem> matches = new ArrayList<>();

        for (CatalogItem entry : itemCatalog) {
            boolean categoryMatch = switch (itemCategory) {
                case "BLOCKS" -> entry.block();
                case "STACKABLE" -> entry.stackable() && !entry.block();
                case "EQUIPMENT" -> !entry.stackable() && !entry.block();
                case "MODDED" -> !entry.vanilla();
                default -> true;
            };

            if (!categoryMatch) continue;
            if (!query.isEmpty()
                    && !entry.name().toLowerCase(Locale.ROOT).contains(query)
                    && !entry.id().toLowerCase(Locale.ROOT).contains(query)) {
                continue;
            }
            matches.add(entry);
        }

        filteredItems = List.copyOf(matches);
        int pageSize = Math.max(1, itemColumns * itemRows);
        int maxPage = Math.max(0, (filteredItems.size() - 1) / pageSize);
        itemPage = Math.min(itemPage, maxPage);

        if (findSelectedItem() == null && !filteredItems.isEmpty()) {
            CatalogItem first = filteredItems.get(0);
            selectedItemId = first.id();
            selectedItemName = first.name();
        }
    }

    private CatalogItem findSelectedItem() {
        if (itemCatalog == null) return null;
        for (CatalogItem entry : itemCatalog) {
            if (entry.id().equals(selectedItemId)) return entry;
        }
        return null;
    }

    private void buildSidebar() {
        int y = 84;
        for (NavItem item : navItems) {
            String label = (activePage.equals(item.id()) ? "•  " : "   ") + item.label();
            addRenderableWidget(Button.builder(Component.literal(label), button -> switchPage(item.id()))
                    .bounds(12, y, sidebarWidth - 24, 28)
                    .build());
            y += 35;
        }

        addRenderableWidget(Button.builder(Component.literal("CLOSE PANEL"), button -> onClose())
                .bounds(12, panelBottom - 40, sidebarWidth - 24, 28)
                .build());
    }

    private void switchPage(String page) {
        pendingCommand = null;
        activePage = page;
        init();
    }

    private void buildPage() {
        int top = 108;
        switch (activePage) {
            case "PLAYERS" -> buildPlayersPage(top);
            case "GAMEMODE" -> buildActionPage(top, "GAME MODE", "Change a player's game mode and progression.", List.of(
                    new Action("SURVIVAL", "gamemode survival %target%"),
                    new Action("CREATIVE", "gamemode creative %target%"),
                    new Action("ADVENTURE", "gamemode adventure %target%"),
                    new Action("SPECTATOR", "gamemode spectator %target%"),
                    new Action("+ 100 LEVELS", "experience add %target% 100 levels"),
                    new Action("RESET XP", "experience set %target% 0 levels")
            ));
            case "WORLD" -> buildActionPage(top, "WORLD CONTROL", "Time, weather, difficulty and world spawn shortcuts.", List.of(
                    new Action("SET DAY", "time set day"),
                    new Action("SET NIGHT", "time set night"),
                    new Action("SET NOON", "time set noon"),
                    new Action("SET MIDNIGHT", "time set midnight"),
                    new Action("WEATHER CLEAR", "weather clear"),
                    new Action("WEATHER RAIN", "weather rain"),
                    new Action("THUNDERSTORM", "weather thunder"),
                    new Action("DIFFICULTY PEACEFUL", "difficulty peaceful"),
                    new Action("DIFFICULTY EASY", "difficulty easy"),
                    new Action("DIFFICULTY NORMAL", "difficulty normal"),
                    new Action("DIFFICULTY HARD", "difficulty hard"),
                    new Action("SET WORLD SPAWN", "setworldspawn"),
                    new Action("SET MY SPAWNPOINT", "spawnpoint @s")
            ));
            case "ITEMS" -> buildItemsPage(top);
            case "MOBS" -> buildActionPage(top, "MOB CONTROL", "Spawn creatures near yourself or remove selected nearby mobs.", List.of(
                    new Action("SUMMON ZOMBIE", "summon minecraft:zombie ~ ~ ~"),
                    new Action("SUMMON SKELETON", "summon minecraft:skeleton ~ ~ ~"),
                    new Action("SUMMON CREEPER", "summon minecraft:creeper ~ ~ ~"),
                    new Action("SUMMON ENDERMAN", "summon minecraft:enderman ~ ~ ~"),
                    new Action("SUMMON IRON GOLEM", "summon minecraft:iron_golem ~ ~ ~"),
                    new Action("SUMMON WARDEN", "summon minecraft:warden ~ ~ ~"),
                    new Action("REMOVE NEARBY ZOMBIES", "kill @e[type=minecraft:zombie,distance=..32]"),
                    new Action("REMOVE NEARBY SKELETONS", "kill @e[type=minecraft:skeleton,distance=..32]"),
                    new Action("REMOVE NEARBY CREEPERS", "kill @e[type=minecraft:creeper,distance=..32]"),
                    new Action("CLEAR DROPPED ITEMS", "kill @e[type=minecraft:item,distance=..32]")
            ));
            case "EFFECTS" -> buildEffectsPage(top);
            case "COMMANDS" -> buildCommandsPage(top);
            default -> buildOverviewPage(top);
        }
    }

    private void buildOverviewPage(int top) {
        drawSectionWidgets(top, "CONTROL OVERVIEW", "Quick actions for the current world or connected server.");
        int cardY = top + 54;
        int gap = 9;
        int colW = Math.max(100, (contentWidth - gap * 2) / 3);
        addCardButton("HEAL ME", "effect give @s minecraft:instant_health 1 10 true", contentX, cardY, colW);
        addCardButton("CREATIVE MODE", "gamemode creative @s", contentX + colW + gap, cardY, colW);
        addCardButton("CLEAR WEATHER", "weather clear", contentX + 2 * (colW + gap), cardY, colW);
        addCardButton("GIVE DIAMONDS", "give @s minecraft:diamond 64", contentX, cardY + 48, colW);
        addCardButton("SET DAY", "time set day", contentX + colW + gap, cardY + 48, colW);
        addCardButton("CLEAR EFFECTS", "effect clear @s", contentX + 2 * (colW + gap), cardY + 48, colW);

        int infoY = cardY + 128;
        addRenderableWidget(Button.builder(Component.literal("OPEN PLAYER MANAGER"), b -> switchPage("PLAYERS"))
                .bounds(contentX, infoY, Math.min(230, contentWidth), 30).build());
        addRenderableWidget(Button.builder(Component.literal("OPEN ITEM BROWSER"), b -> switchPage("ITEMS"))
                .bounds(contentX + Math.min(242, Math.max(0, contentWidth - 150)), infoY,
                        Math.min(230, contentWidth), 30).build());
        addRenderableWidget(Button.builder(Component.literal("OPEN COMMAND CENTER"), b -> switchPage("COMMANDS"))
                .bounds(contentX, infoY + 42, Math.min(230, contentWidth), 30).build());
    }

    private void buildPlayersPage(int top) {
        drawSectionWidgets(top, "PLAYER MANAGER", "Choose a target selector or enter a player name / vanilla selector.");
        targetInput = new EditBox(font, contentX, top + 54, Math.min(340, contentWidth - 12), 24,
                Component.literal("Target selector"));
        targetInput.setMaxLength(128);
        targetInput.setValue("@s");
        addRenderableWidget(targetInput);

        addRenderableWidget(Button.builder(Component.literal("SELECT SELF"), b -> targetInput.setValue("@s"))
                .bounds(contentX + Math.min(350, contentWidth - 100), top + 52, 110, 28).build());
        addRenderableWidget(Button.builder(Component.literal("SELECT ALL"), b -> targetInput.setValue("@a"))
                .bounds(contentX + Math.min(468, contentWidth - 100), top + 52, 110, 28).build());

        buildActionGrid(top + 100, List.of(
                new Action("HEAL PLAYER", "effect give %target% minecraft:instant_health 1 10 true"),
                new Action("FEED PLAYER", "effect give %target% minecraft:saturation 10 1 true"),
                new Action("KILL PLAYER", "kill %target%"),
                new Action("TELEPORT PLAYER TO ME", "tp %target% @s"),
                new Action("FREEZE PLAYER", "effect give %target% minecraft:slowness 999999 255 true"),
                new Action("UNFREEZE PLAYER", "effect clear %target% minecraft:slowness"),
                new Action("CLEAR INVENTORY", "clear %target%"),
                new Action("KICK PLAYER", "kick %target% HIRAD_Admin_Panel"),
                new Action("BAN PLAYER", "ban %target% HIRAD_Admin_Panel"),
                new Action("UNBAN PLAYER", "pardon %target%"),
                new Action("GRANT OP", "op %target%"),
                new Action("REMOVE OP", "deop %target%"),
                new Action("WHITELIST ADD", "whitelist add %target%"),
                new Action("WHITELIST REMOVE", "whitelist remove %target%")
        ));
    }

    private void buildItemsPage(int top) {
        drawSectionWidgets(top, "ITEM BROWSER", "Search the active Minecraft registry, including items supplied by installed mods.");

        itemRows = height < 540 ? 2 : height < 620 ? 3 : 4;
        itemColumns = Math.max(2, Math.min(4, contentWidth / 215));
        itemGridStartY = top + 98;
        itemGridCellWidth = Math.max(112, (contentWidth - (itemColumns - 1) * 8) / itemColumns);

        itemSearch = new EditBox(font, contentX, top + 42, Math.max(120, contentWidth - 166), 24,
                Component.literal("Search all items"));
        itemSearch.setMaxLength(64);
        itemSearch.setValue(searchQuery);
        addRenderableWidget(itemSearch);

        addRenderableWidget(Button.builder(Component.literal("SEARCH"), b -> applySearch())
                .bounds(contentX + contentWidth - 158, top + 40, 78, 28).build());
        addRenderableWidget(Button.builder(Component.literal("RESET"), b -> {
            searchQuery = "";
            itemCategory = "ALL";
            itemPage = 0;
            init();
        }).bounds(contentX + contentWidth - 74, top + 40, 72, 28).build());

        String[] categories = {"ALL", "BLOCKS", "STACKABLE", "EQUIPMENT", "MODDED"};
        int categoryGap = 5;
        int categoryWidth = (contentWidth - categoryGap * 4) / categories.length;
        for (int i = 0; i < categories.length; i++) {
            String category = categories[i];
            String label = itemCategory.equals(category) ? "✓ " + category : category;
            addRenderableWidget(Button.builder(Component.literal(label), b -> {
                itemCategory = category;
                itemPage = 0;
                init();
            }).bounds(contentX + i * (categoryWidth + categoryGap), top + 72, categoryWidth, 22).build());
        }

        int pageSize = itemColumns * itemRows;
        int start = itemPage * pageSize;
        int end = Math.min(filteredItems.size(), start + pageSize);
        for (int i = start; i < end; i++) {
            CatalogItem entry = filteredItems.get(i);
            int local = i - start;
            int col = local % itemColumns;
            int row = local / itemColumns;
            int x = contentX + col * (itemGridCellWidth + 8);
            int y = itemGridStartY + row * 38;
            Button tileButton = Button.builder(Component.empty(), b -> {
                selectedItemId = entry.id();
                selectedItemName = entry.name();
                init();
            }).bounds(x, y, itemGridCellWidth, 33).build();
            addRenderableWidget(tileButton);
            visibleItemTiles.add(new ItemTile(x, y, itemGridCellWidth, 33, entry));
        }

        int pageCount = Math.max(1, (filteredItems.size() + pageSize - 1) / pageSize);
        int navY = itemGridStartY + itemRows * 38 + 1;
        addRenderableWidget(Button.builder(Component.literal("‹ PREVIOUS"), b -> {
            itemPage = Math.max(0, itemPage - 1);
            init();
        }).bounds(contentX, navY, 112, 25).build());
        addRenderableWidget(Button.builder(Component.literal("NEXT ›"), b -> {
            itemPage = Math.min(pageCount - 1, itemPage + 1);
            init();
        }).bounds(contentX + 120, navY, 100, 25).build());

        CatalogItem selected = findSelectedItem();
        if (selected != null) {
            selectedItemName = selected.name();
            String details = selected.name() + "   •   " + selected.id();
            addRenderableWidget(Button.builder(Component.literal("SELECTED: " + fit(details, Math.max(24, contentWidth / 6))), b -> {
                searchQuery = selected.id();
                itemCategory = "ALL";
                itemPage = 0;
                init();
            }).bounds(contentX + 230, navY, Math.max(120, contentWidth - 230), 25).build());
        }

        int recipientY = navY + 54;
        addRenderableWidget(Button.builder(Component.literal("ALL ONLINE PLAYERS"), b -> {
            selectedTarget = "@a";
            playerCycleIndex = -1;
            init();
        }).bounds(contentX, recipientY, Math.max(110, contentWidth / 3 - 6), 27).build());

        addRenderableWidget(Button.builder(Component.literal("SELF"), b -> {
            selectedTarget = "@s";
            playerCycleIndex = -1;
            init();
        }).bounds(contentX + contentWidth / 3, recipientY, Math.max(76, contentWidth / 4 - 6), 27).build());

        String playerLabel = currentPlayerTargetLabel();
        addRenderableWidget(Button.builder(Component.literal(playerLabel), b -> cyclePlayerTarget())
                .bounds(contentX + contentWidth * 7 / 12, recipientY,
                        Math.max(120, contentWidth * 5 / 12), 27).build());

        int amountY = recipientY + 45;
        amountInput = new EditBox(font, contentX, amountY + 1, 58, 24, Component.literal("Amount"));
        amountInput.setMaxLength(2);
        amountInput.setValue(amountValue);
        amountInput.setResponder(value -> amountValue = value);
        addRenderableWidget(amountInput);

        addRenderableWidget(Button.builder(Component.literal("−"), b -> changeAmount(-1))
                .bounds(contentX + 64, amountY, 28, 26).build());
        addRenderableWidget(Button.builder(Component.literal("+"), b -> changeAmount(1))
                .bounds(contentX + 96, amountY, 28, 26).build());
        addRenderableWidget(Button.builder(Component.literal("×1"), b -> setAmount(1))
                .bounds(contentX + 134, amountY, 42, 26).build());
        addRenderableWidget(Button.builder(Component.literal("×16"), b -> setAmount(16))
                .bounds(contentX + 180, amountY, 48, 26).build());
        addRenderableWidget(Button.builder(Component.literal("×64"), b -> setAmount(64))
                .bounds(contentX + 232, amountY, 48, 26).build());

        addRenderableWidget(Button.builder(Component.literal("GIVE SELECTED ITEM"), b -> confirmGiveItem())
                .bounds(contentX + Math.max(290, contentWidth - 190), amountY - 1, 184, 28).build());
    }

    private String selectedTarget = "@a";

    private void cyclePlayerTarget() {
        if (onlinePlayerNames.isEmpty()) {
            statusText = "No online player names are available yet.";
            return;
        }
        int currentIndex = onlinePlayerNames.indexOf(selectedTarget);
        playerCycleIndex = currentIndex < 0 ? 0 : (currentIndex + 1) % onlinePlayerNames.size();
        selectedTarget = onlinePlayerNames.get(playerCycleIndex);
        init();
    }

    private String currentPlayerTargetLabel() {
        if ("@a".equals(selectedTarget) || "@s".equals(selectedTarget)) return "CHOOSE PLAYER ›";
        if (onlinePlayerNames.isEmpty()) return "PLAYER: NONE ONLINE";
        return "PLAYER: " + fit(selectedTarget, 22) + "  ›";
    }

    private void setAmount(int amount) {
        amountValue = Integer.toString(Math.max(1, Math.min(99, amount)));
        init();
    }

    private void changeAmount(int delta) {
        int amount;
        try {
            amount = Integer.parseInt(amountInput == null ? amountValue : amountInput.getValue());
        } catch (NumberFormatException exception) {
            amount = 1;
        }
        setAmount(amount + delta);
    }

    private void confirmGiveItem() {
        CatalogItem selected = findSelectedItem();
        if (selected == null) {
            statusText = "Select an item first.";
            return;
        }

        int amount;
        try {
            amount = Integer.parseInt(amountInput == null ? amountValue : amountInput.getValue().trim());
        } catch (NumberFormatException exception) {
            statusText = "Amount must be a number between 1 and 99.";
            return;
        }
        if (amount < 1 || amount > 99) {
            statusText = "Amount must be between 1 and 99.";
            return;
        }

        if (!SAFE_ITEM.matcher(selected.id()).matches()) {
            statusText = "This item has an invalid registry ID and cannot be selected.";
            return;
        }
        if (!"@a".equals(selectedTarget) && !"@s".equals(selectedTarget)
                && !SAFE_TARGET.matcher(selectedTarget).matches()) {
            statusText = "Invalid player target.";
            return;
        }

        String recipient = targetDisplayName();
        String command = "give " + selectedTarget + " " + selected.id() + " " + amount;
        requestConfirmation(
                "CONFIRM ITEM GIVE",
                "Give " + amount + " × " + selected.name() + " to " + recipient + "?",
                command
        );
    }

    private String targetDisplayName() {
        if ("@a".equals(selectedTarget)) return "all online players";
        if ("@s".equals(selectedTarget)) return "yourself";
        return selectedTarget;
    }

    private void buildEffectsPage(int top) {
        drawSectionWidgets(top, "PLAYER EFFECTS", "Apply or clear vanilla status effects on the selected target.");
        targetInput = new EditBox(font, contentX, top + 52, Math.min(320, contentWidth - 10), 24,
                Component.literal("Target selector"));
        targetInput.setValue("@s");
        targetInput.setMaxLength(128);
        addRenderableWidget(targetInput);

        buildActionGrid(top + 96, List.of(
                new Action("SPEED", "effect give %target% minecraft:speed 120 2 true"),
                new Action("JUMP BOOST", "effect give %target% minecraft:jump_boost 120 4 true"),
                new Action("STRENGTH", "effect give %target% minecraft:strength 120 2 true"),
                new Action("RESISTANCE", "effect give %target% minecraft:resistance 120 4 true"),
                new Action("FIRE RESISTANCE", "effect give %target% minecraft:fire_resistance 120 0 true"),
                new Action("NIGHT VISION", "effect give %target% minecraft:night_vision 1200 0 true"),
                new Action("INVISIBILITY", "effect give %target% minecraft:invisibility 120 0 true"),
                new Action("SLOW FALLING", "effect give %target% minecraft:slow_falling 120 0 true"),
                new Action("CLEAR ALL EFFECTS", "effect clear %target%")
        ));
    }

    private void buildCommandsPage(int top) {
        drawSectionWidgets(top, "COMMAND CENTER", "Enter a command supported by the connected world/server. Server permissions still apply.");
        commandInput = new EditBox(font, contentX, top + 53, Math.max(180, contentWidth - 150), 24,
                Component.literal("Command"));
        commandInput.setValue("time set day");
        commandInput.setMaxLength(256);
        addRenderableWidget(commandInput);
        addRenderableWidget(Button.builder(Component.literal("EXECUTE"), b -> executeCustomCommand())
                .bounds(contentX + Math.max(190, contentWidth - 138), top + 51, 126, 28).build());

        buildActionGrid(top + 103, List.of(
                new Action("LIST PLAYERS", "list"),
                new Action("HELP", "help"),
                new Action("LOCATE VILLAGE", "locate structure minecraft:village_plains"),
                new Action("LOCATE STRONGHOLD", "locate structure minecraft:stronghold"),
                new Action("LOCATE ANCIENT CITY", "locate structure minecraft:ancient_city"),
                new Action("CLEAR MY EFFECTS", "effect clear @s"),
                new Action("SAVE WORLD", "save-all"),
                new Action("SHOW WORLD SEED", "seed")
        ));
    }

    private void buildActionPage(int top, String title, String subtitle, List<Action> actions) {
        drawSectionWidgets(top, title, subtitle);
        if ("GAMEMODE".equals(activePage)) {
            targetInput = new EditBox(font, contentX, top + 52, Math.min(320, contentWidth - 10), 24,
                    Component.literal("Target selector"));
            targetInput.setValue("@s");
            targetInput.setMaxLength(128);
            addRenderableWidget(targetInput);
            buildActionGrid(top + 96, actions);
        } else {
            buildActionGrid(top + 55, actions);
        }
    }

    private void drawSectionWidgets(int top, String title, String subtitle) {
        pageTitle = title;
        pageSubtitle = subtitle;
        pageTop = top;
    }

    private void buildActionGrid(int startY, List<Action> actions) {
        int gap = 8;
        int colWidth = Math.max(100, (contentWidth - gap) / 2);
        for (int i = 0; i < actions.size(); i++) {
            Action action = actions.get(i);
            int col = i % 2;
            int row = i / 2;
            int x = contentX + col * (colWidth + gap);
            int y = startY + row * 39;
            addRenderableWidget(Button.builder(Component.literal(action.label()), b -> runTemplate(action.command()))
                    .bounds(x, y, colWidth, 30)
                    .build());
        }
    }

    private void addCardButton(String label, String command, int x, int y, int buttonWidth) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> executeWithConfirmation(command))
                .bounds(x, y, buttonWidth, 34).build());
    }

    private void runTemplate(String template) {
        String target = getTarget();
        if (target == null) return;
        executeWithConfirmation(template.replace("%target%", target));
    }

    private String getTarget() {
        String target = targetInput == null ? "@s" : targetInput.getValue().trim();
        if (target.isEmpty()) target = "@s";
        if (!SAFE_TARGET.matcher(target).matches()) {
            statusText = "Invalid target. Use a player name or selector such as @s or @a.";
            return null;
        }
        return target;
    }

    private void executeCustomCommand() {
        if (commandInput == null) return;
        String command = commandInput.getValue().trim();
        if (command.isEmpty()) {
            statusText = "Enter a command first.";
            return;
        }
        executeWithConfirmation(command);
    }

    private void executeWithConfirmation(String rawCommand) {
        String command = normalizeCommand(rawCommand);
        if (command.isEmpty()) return;

        if (requiresConfirmation(command)) {
            requestConfirmation("CONFIRM ADMIN ACTION", "Run this command on the connected server?", command);
        } else {
            sendCommand(command);
        }
    }

    private boolean requiresConfirmation(String command) {
        String normalized = command.toLowerCase(Locale.ROOT);
        return normalized.startsWith("kill ")
                || normalized.startsWith("clear ")
                || normalized.startsWith("kick ")
                || normalized.startsWith("ban ")
                || normalized.startsWith("op ")
                || normalized.startsWith("deop ")
                || normalized.startsWith("pardon ")
                || normalized.startsWith("whitelist remove ");
    }

    private String normalizeCommand(String rawCommand) {
        String command = rawCommand == null ? "" : rawCommand.trim();
        while (command.startsWith("/")) command = command.substring(1).trim();
        return command;
    }

    private void requestConfirmation(String title, String description, String command) {
        pendingTitle = title;
        pendingDescription = description;
        pendingCommand = command;
        init();
    }

    private void buildConfirmationWidgets() {
        int centerX = width / 2;
        int centerY = height / 2;
        addRenderableWidget(Button.builder(Component.literal("CANCEL"), b -> cancelConfirmation())
                .bounds(centerX - 158, centerY + 48, 138, 30).build());
        addRenderableWidget(Button.builder(Component.literal("CONFIRM & EXECUTE"), b -> confirmPendingCommand())
                .bounds(centerX + 20, centerY + 48, 170, 30).build());
    }

    private void cancelConfirmation() {
        pendingCommand = null;
        pendingTitle = null;
        pendingDescription = null;
        statusText = "Action cancelled.";
        init();
    }

    private void confirmPendingCommand() {
        String command = pendingCommand;
        pendingCommand = null;
        pendingTitle = null;
        pendingDescription = null;
        init();
        if (command != null) sendCommand(command);
    }

    private void sendCommand(String rawCommand) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            statusText = "No connected world or server.";
            return;
        }

        String command = normalizeCommand(rawCommand);
        if (command.isEmpty()) return;

        // Send a real command packet. Nothing is copied into chat or typed into
        // the chat input. The connected server checks syntax and permissions.
        minecraft.getConnection().sendCommand(command);
        statusText = "Submitted /" + command + " — check server feedback for the result.";
    }

    private void applySearch() {
        searchQuery = itemSearch == null ? "" : itemSearch.getValue().trim();
        itemPage = 0;
        init();
    }

    private void drawItemTiles(GuiGraphics graphics) {
        for (ItemTile tile : visibleItemTiles) {
            CatalogItem entry = tile.item();
            if (entry.id().equals(selectedItemId)) {
                graphics.fill(tile.x(), tile.y(), tile.x() + tile.width(), tile.y() + 2, ACCENT);
                graphics.fill(tile.x(), tile.y() + tile.height() - 2, tile.x() + tile.width(), tile.y() + tile.height(), ACCENT);
                graphics.fill(tile.x(), tile.y(), tile.x() + 2, tile.y() + tile.height(), ACCENT);
                graphics.fill(tile.x() + tile.width() - 2, tile.y(), tile.x() + tile.width(), tile.y() + tile.height(), ACCENT);
            }

            graphics.renderItem(entry.stack(), tile.x() + 7, tile.y() + 8);
            String name = fit(entry.name(), Math.max(30, tile.width() - 36));
            graphics.drawString(font, name, tile.x() + 29, tile.y() + 8, TEXT, false);
            String id = fit(entry.id(), Math.max(30, tile.width() - 36));
            graphics.drawString(font, id, tile.x() + 29, tile.y() + 19, MUTED, false);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        if (pendingCommand != null) {
            renderConfirmationOverlay(graphics, mouseX, mouseY, partialTick);
            return;
        }

        renderDashboardFrame(graphics);
        super.render(graphics, mouseX, mouseY, partialTick);

        if ("ITEMS".equals(activePage)) {
            drawItemTiles(graphics);
            int pageSize = Math.max(1, itemColumns * itemRows);
            int pageCount = Math.max(1, (filteredItems.size() + pageSize - 1) / pageSize);
            int navY = itemGridStartY + itemRows * 38 + 1;
            graphics.drawString(font, "PAGE " + (itemPage + 1) + " / " + pageCount
                            + "     " + filteredItems.size() + " ITEMS FOUND",
                    contentX + 235, navY + 8, MUTED, false);

            CatalogItem selected = findSelectedItem();
            if (selected != null) {
                graphics.drawString(font, "SELECTED ITEM: " + selected.name()
                                + "  (" + selected.id() + ")",
                        contentX, navY + 30, ACCENT, false);
            } else {
                graphics.drawString(font, "No item matches this search. Try another name or category.",
                        contentX, navY + 30, MUTED, false);
            }

            graphics.drawString(font, "GIVE TO:", contentX, navY + 40, MUTED, false);
            graphics.drawString(font, "AMOUNT (1–99):", contentX, navY + 83, MUTED, false);
        }
    }

    /**
     * Render the dashboard as a translucent overlay. The lower HUD band is
     * intentionally not painted at all, so the hotbar, health, hunger and XP
     * remain visible beneath the admin panel.
     */
    private void renderDashboardFrame(GuiGraphics graphics) {
        int overlayBottom = panelBottom;

        // Dim only the world behind the dashboard. Do not paint over the
        // reserved HUD area at the bottom of the display.
        graphics.fill(0, 0, width, overlayBottom, OVERLAY_DIM);
        graphics.fill(0, 0, sidebarWidth, overlayBottom, SIDEBAR);
        graphics.fill(sidebarWidth, 0, width, 62, HEADER);
        graphics.fill(sidebarWidth, 61, width, 63, ACCENT);

        // Sidebar brand.
        graphics.fill(16, 18, 42, 44, ACCENT);
        graphics.drawCenteredString(font, "H", 29, 25, 0xFF061320);
        graphics.drawString(font, "HIRAD", 52, 20, TEXT, false);
        graphics.drawString(font, "ADMIN SYSTEM", 52, 34, MUTED, false);
        graphics.drawString(font, "CONTROL MODULES", 16, 65, MUTED, false);

        // Highlight the active navigation row without changing the vanilla
        // widget hitboxes or adding any per-frame work.
        int navY = 84;
        for (NavItem item : navItems) {
            if (activePage.equals(item.id())) {
                graphics.fill(8, navY - 2, sidebarWidth - 8, navY + 27, 0xA52B7393);
                graphics.fill(8, navY - 2, 11, navY + 27, ACCENT);
            }
            navY += 35;
        }

        // Main header and real connection state (not a fixed "connected" label).
        graphics.drawString(font, "HIRAD ADMIN CONTROL PANEL", contentX, 18, TEXT, false);
        graphics.drawString(font, "VISUAL ADMINISTRATION  •  V2.1 HUD-SAFE", contentX, 36, MUTED, false);
        Minecraft minecraft = Minecraft.getInstance();
        boolean connected = minecraft.player != null && minecraft.getConnection() != null;
        int statusColor = connected ? 0xFF67E3B3 : 0xFFFFC36B;
        String connectionLabel = connected ? "●  WORLD CONNECTED" : "●  NO WORLD";
        graphics.fill(width - 174, 17, width - 18, 44, PANEL_ALT);
        graphics.drawCenteredString(font, connectionLabel, width - 96, 27, statusColor);

        // Main work area.
        graphics.fill(contentX - 10, 78, width - 18, overlayBottom - 10, CONTENT_SURFACE);
        graphics.fill(contentX - 10, 78, contentX - 7, overlayBottom - 10, ACCENT);
        graphics.drawString(font, pageTitle, contentX + 8, pageTop - 22, ACCENT, false);
        graphics.drawString(font, pageSubtitle, contentX + 8, pageTop - 5, MUTED, false);

        // Footer stays inside the dashboard frame, above the unpainted HUD band.
        graphics.fill(sidebarWidth, overlayBottom - 38, width - 18, overlayBottom - 10, 0xE00D1C2E);
        graphics.drawString(font, "P  CLOSE PANEL  •  HOTBAR / HUD PRESERVED",
                contentX, overlayBottom - 27, MUTED, false);
        graphics.drawString(font, fit(statusText, Math.max(12, (width - contentX - 370) / 6)),
                Math.max(contentX + 250, width - 345), overlayBottom - 27, 0xFF8FDFFF, false);
    }

    private void renderConfirmationOverlay(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        // Confirmation screens preserve the same bottom HUD band as the main UI.
        graphics.fill(0, 0, width, panelBottom, OVERLAY_DIM);
        graphics.fill(0, 0, width, 62, HEADER);
        graphics.fill(0, 61, width, 63, ACCENT);
        graphics.drawString(font, "HIRAD ADMIN CONTROL PANEL", 28, 24, TEXT, false);

        int boxWidth = Math.min(520, width - 40);
        int boxHeight = 190;
        int left = (width - boxWidth) / 2;
        int top = (panelBottom - boxHeight) / 2 - 10;
        graphics.fill(left, top, left + boxWidth, top + boxHeight, 0xF011233A);
        graphics.fill(left, top, left + boxWidth, top + 3, ACCENT);
        graphics.drawString(font, pendingTitle == null ? "CONFIRM ACTION" : pendingTitle,
                left + 22, top + 24, ACCENT, false);
        drawWrapped(graphics, pendingDescription == null ? "" : pendingDescription,
                left + 22, top + 58, boxWidth - 44, MUTED);
        graphics.drawString(font, "Nothing runs until you confirm.",
                left + 22, top + 112, TEXT, false);
        graphics.drawString(font, "The server will still enforce your permissions.",
                left + 22, top + 130, MUTED, false);
        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private void drawWrapped(GuiGraphics graphics, String text, int x, int y, int maxWidth, int color) {
        if (text == null || text.isBlank()) return;
        StringBuilder line = new StringBuilder();
        int lineY = y;
        for (String word : text.split("\\s+")) {
            String candidate = line.isEmpty() ? word : line + " " + word;
            if (font.width(candidate) > maxWidth && !line.isEmpty()) {
                graphics.drawString(font, line.toString(), x, lineY, color, false);
                line.setLength(0);
                line.append(word);
                lineY += 18;
            } else {
                if (!line.isEmpty()) line.append(' ');
                line.append(word);
            }
        }
        if (!line.isEmpty()) graphics.drawString(font, line.toString(), x, lineY, color, false);
    }

    private String fit(String value, int maxWidth) {
        if (value == null) return "";
        String result = value;
        while (!result.isEmpty() && font.width(result) > maxWidth) {
            result = result.substring(0, result.length() - 1);
        }
        return result.equals(value) ? result : result + "…";
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (pendingCommand != null) {
            int centerX = width / 2;
            int centerY = height / 2;
            boolean insideModalButtons = event.y() >= centerY + 48 && event.y() <= centerY + 78
                    && event.x() >= centerX - 158 && event.x() <= centerX + 190;
            if (!insideModalButtons) return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        int keyCode = event.key();
        if (pendingCommand != null && keyCode == 256) {
            cancelConfirmation();
            return true;
        }
        if ("ITEMS".equals(activePage) && pendingCommand == null && keyCode == 257) {
            applySearch();
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public void onClose() {
        if (pendingCommand != null) {
            cancelConfirmation();
            return;
        }
        super.onClose();
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record NavItem(String id, String label) {}
    private record Action(String label, String command) {}
    private record CatalogItem(String id, String name, boolean block, boolean stackable,
                               boolean vanilla, ItemStack stack) {}
    private record ItemTile(int x, int y, int width, int height, CatalogItem item) {}
}
