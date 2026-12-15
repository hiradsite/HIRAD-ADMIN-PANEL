package com.hirad.adminpanel.client;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * Full-screen command dashboard. It deliberately uses the vanilla command
 * connection: the integrated or dedicated server remains responsible for
 * validating permissions and command syntax.
 */
public final class AdminPanelScreen extends Screen {
    private static final int BG = 0xFF07111F;
    private static final int SIDEBAR = 0xFF0B192B;
    private static final int HEADER = 0xFF0E2035;
    private static final int PANEL = 0xFF10243B;
    private static final int PANEL_ALT = 0xFF142B45;
    private static final int ACCENT = 0xFF39C9FF;
    private static final int MUTED = 0xFF91A9C4;
    private static final Pattern SAFE_TARGET = Pattern.compile("[A-Za-z0-9_@\\[\\]{}=,!:.+\\-]+", Pattern.CASE_INSENSITIVE);
    private static final Pattern SAFE_ITEM = Pattern.compile("[A-Za-z0-9_./:-]+");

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
    private EditBox targetInput;
    private EditBox itemInput;
    private EditBox amountInput;
    private EditBox commandInput;
    private int sidebarWidth;
    private int contentX;
    private int contentWidth;

    public AdminPanelScreen() {
        super(Component.literal("HIRAD ADMIN CONTROL PANEL"));
    }

    @Override
    protected void init() {
        clearWidgets();
        sidebarWidth = Math.max(148, Math.min(188, width / 5));
        contentX = sidebarWidth + 26;
        contentWidth = Math.max(280, width - contentX - 28);
        buildSidebar();
        buildPage();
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
                .bounds(12, height - 44, sidebarWidth - 24, 28)
                .build());
    }

    private void switchPage(String page) {
        activePage = page;
        init();
    }

    private void buildPage() {
        int top = 108;
        switch (activePage) {
            case "PLAYERS" -> buildPlayersPage(top);
            case "GAMEMODE" -> buildActionPage(top, "GAME MODE", "Change the selected player's game mode and progression.", List.of(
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
            case "MOBS" -> buildActionPage(top, "MOB CONTROL", "Summon creatures near yourself or clear selected nearby mobs.", List.of(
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
        int colW = Math.max(125, (contentWidth - 18) / 3);
        addCardButton("HEAL ME", "effect give @s minecraft:instant_health 1 10 true", contentX, cardY, colW);
        addCardButton("CREATIVE MODE", "gamemode creative @s", contentX + colW + 9, cardY, colW);
        addCardButton("CLEAR WEATHER", "weather clear", contentX + 2 * (colW + 9), cardY, colW);
        addCardButton("GIVE DIAMONDS", "give @s minecraft:diamond 64", contentX, cardY + 48, colW);
        addCardButton("SET DAY", "time set day", contentX + colW + 9, cardY + 48, colW);
        addCardButton("CLEAR EFFECTS", "effect clear @s", contentX + 2 * (colW + 9), cardY + 48, colW);

        int infoY = cardY + 128;
        addRenderableWidget(Button.builder(Component.literal("OPEN PLAYER MANAGER"), b -> switchPage("PLAYERS"))
                .bounds(contentX, infoY, Math.min(230, contentWidth), 30).build());
        addRenderableWidget(Button.builder(Component.literal("OPEN COMMAND CENTER"), b -> switchPage("COMMANDS"))
                .bounds(contentX + Math.min(242, contentWidth - 150), infoY, Math.min(230, contentWidth), 30).build());
    }

    private void buildPlayersPage(int top) {
        drawSectionWidgets(top, "PLAYER MANAGER", "Target a username or selector such as @s, @a, @p or @e where supported.");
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
        drawSectionWidgets(top, "ITEMS & GEAR", "Give items to a player. Use a namespaced item ID, for example minecraft:diamond.");
        targetInput = new EditBox(font, contentX, top + 51, Math.min(220, contentWidth / 2 - 10), 24,
                Component.literal("Target"));
        targetInput.setValue("@s");
        targetInput.setMaxLength(128);
        addRenderableWidget(targetInput);

        itemInput = new EditBox(font, contentX + Math.min(232, contentWidth / 2), top + 51,
                Math.max(120, contentWidth / 2 - 8), 24, Component.literal("Item ID"));
        itemInput.setValue("minecraft:diamond");
        itemInput.setMaxLength(128);
        addRenderableWidget(itemInput);

        amountInput = new EditBox(font, contentX, top + 88, 90, 24, Component.literal("Amount"));
        amountInput.setValue("64");
        amountInput.setMaxLength(3);
        addRenderableWidget(amountInput);

        addRenderableWidget(Button.builder(Component.literal("GIVE ITEM"), b -> giveCustomItem())
                .bounds(contentX + 102, top + 86, 130, 28).build());

        buildActionGrid(top + 130, List.of(
                new Action("64 DIAMONDS", "give %target% minecraft:diamond 64"),
                new Action("64 EMERALDS", "give %target% minecraft:emerald 64"),
                new Action("32 GOLDEN APPLES", "give %target% minecraft:golden_apple 32"),
                new Action("NETHERITE INGOTS", "give %target% minecraft:netherite_ingot 32"),
                new Action("NETHERITE SWORD", "give %target% minecraft:netherite_sword 1"),
                new Action("ELYTRA", "give %target% minecraft:elytra 1"),
                new Action("TOTEM OF UNDYING", "give %target% minecraft:totem_of_undying 16"),
                new Action("ENCHANTED GOLDEN APPLE", "give %target% minecraft:enchanted_golden_apple 16")
        ));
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
        drawSectionWidgets(top, "COMMAND CENTER", "Enter any command supported by this world/server. The server decides whether you may run it.");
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
        if (activePage.equals("GAMEMODE")) {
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
        // The title/subtitle are drawn in render() so they remain crisp above the widgets.
        pageTitle = title;
        pageSubtitle = subtitle;
        pageTop = top;
    }

    private String pageTitle = "CONTROL OVERVIEW";
    private String pageSubtitle = "";
    private int pageTop = 108;

    private void buildActionGrid(int startY, List<Action> actions) {
        int gap = 10;
        int colWidth = Math.max(120, (contentWidth - gap) / 2);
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

    private void addCardButton(String label, String command, int x, int y, int width) {
        addRenderableWidget(Button.builder(Component.literal(label), b -> runCommand(command))
                .bounds(x, y, width, 34).build());
    }

    private void runTemplate(String template) {
        String target = getTarget();
        if (target == null) return;
        runCommand(template.replace("%target%", target));
    }

    private String getTarget() {
        String target = targetInput == null ? "@s" : targetInput.getValue().trim();
        if (target.isEmpty()) target = "@s";
        if (!SAFE_TARGET.matcher(target).matches()) {
            statusText = "Invalid target. Use a player name or a simple selector such as @s or @a.";
            return null;
        }
        return target;
    }

    private void giveCustomItem() {
        String target = getTarget();
        if (target == null) return;
        String item = itemInput == null ? "minecraft:diamond" : itemInput.getValue().trim();
        if (!SAFE_ITEM.matcher(item).matches()) {
            statusText = "Invalid item ID. Example: minecraft:diamond";
            return;
        }
        int amount;
        try {
            amount = Integer.parseInt(amountInput.getValue().trim());
        } catch (NumberFormatException exception) {
            statusText = "Amount must be a number between 1 and 64.";
            return;
        }
        if (amount < 1 || amount > 64) {
            statusText = "Amount must be between 1 and 64.";
            return;
        }
        runCommand("give " + target + " " + item + " " + amount);
    }

    private void executeCustomCommand() {
        if (commandInput == null) return;
        String command = commandInput.getValue().trim();
        if (command.isEmpty()) {
            statusText = "Enter a command first.";
            return;
        }
        runCommand(command);
    }

    private void runCommand(String rawCommand) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.getConnection() == null) {
            statusText = "No connected world or server.";
            return;
        }

        String command = rawCommand.trim();
        while (command.startsWith("/")) command = command.substring(1).trim();
        if (command.isEmpty()) return;

        // ClientPacketListener sends a normal command packet. The server applies
        // the same permission checks as if the player had typed the command.
        minecraft.getConnection().sendCommand(command);
        statusText = "Command sent: /" + command;
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        graphics.fill(0, 0, width, height, BG);
        graphics.fill(0, 0, sidebarWidth, height, SIDEBAR);
        graphics.fill(sidebarWidth, 0, width, 62, HEADER);
        graphics.fill(sidebarWidth, 61, width, 63, ACCENT);

        // Brand and sidebar decoration.
        graphics.fill(16, 18, 42, 44, ACCENT);
        graphics.drawCenteredString(font, "H", 29, 25, 0xFF061320);
        graphics.drawString(font, "HIRAD", 52, 20, 0xFFFFFFFF, false);
        graphics.drawString(font, "ADMIN SYSTEM", 52, 34, MUTED, false);
        graphics.drawString(font, "CONTROL MODULES", 16, 65, MUTED, false);

        // Main header.
        graphics.drawString(font, "HIRAD ADMIN CONTROL PANEL", contentX, 18, 0xFFFFFFFF, false);
        graphics.drawString(font, "FULL-SCREEN SERVER & WORLD MANAGEMENT", contentX, 36, MUTED, false);
        graphics.fill(width - 170, 18, width - 20, 43, PANEL_ALT);
        graphics.drawCenteredString(font, "●  CLIENT CONNECTED", width - 95, 27, 0xFF67E3B3);

        // Main content surface.
        int panelTop = 78;
        graphics.fill(contentX - 10, panelTop, width - 18, height - 58, 0xFF0A1728);
        graphics.fill(contentX - 10, panelTop, contentX - 7, height - 58, ACCENT);
        graphics.drawString(font, pageTitle, contentX + 8, pageTop - 22, ACCENT, false);
        graphics.drawString(font, pageSubtitle, contentX + 8, pageTop - 5, MUTED, false);

        // Footer status strip.
        graphics.fill(sidebarWidth, height - 34, width, height, 0xFF0D1C2E);
        graphics.drawString(font, "P  OPEN/CLOSE   •   COMMANDS ARE SERVER-VALIDATED", contentX, height - 22, MUTED, false);
        graphics.drawString(font, trimStatus(statusText, Math.max(20, (width - contentX - 340) / 6)),
                Math.max(contentX + 250, width - 330), height - 22, 0xFF8FDFFF, false);

        super.render(graphics, mouseX, mouseY, partialTick);
    }

    private String trimStatus(String value, int maxChars) {
        if (value == null || value.length() <= maxChars) return value == null ? "" : value;
        return value.substring(0, Math.max(0, maxChars - 3)) + "...";
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    private record NavItem(String id, String label) {
    }

    private record Action(String label, String command) {
    }
}
