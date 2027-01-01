# HIRAD Admin Panel

A HUD-safe, client-side Minecraft administration dashboard for **Minecraft Java 1.21.11 + Forge 61.2.4**.

## Features

- Translucent dark dashboard with a sidebar, category pages, and a compact status footer.
- Leaves the lower HUD area untouched so the hotbar, health, hunger, armor and experience bar remain visible while the panel is open.
- Press **P** to open or close the panel. The key is polled directly, so no key-mapping event registration is required. The hotkey is currently fixed to P (not listed in Options → Controls).
- Player actions: heal, feed, kill, teleport to you, freeze/unfreeze, clear inventory, kick, ban/unban, OP/de-OP and whitelist add/remove.
- Game mode and XP controls.
- World time, weather, difficulty and spawn controls.
- Searchable visual item browser populated from the active Minecraft item registry, including items added by installed mods.
- Select an item by name/icon, choose All Online Players, yourself, or an online player, set the amount, preview the action, and confirm before sending it.
- Confirmation screens for destructive player/admin commands.
- Mob spawning and selected nearby mob cleanup.
- Status effects: speed, jump boost, strength, resistance, fire resistance, night vision, invisibility, slow falling and clear effects.
- Command Center: enter a vanilla or modded command and run it from the GUI.

## Single-player and multiplayer

The mod is client-side. Install the JAR in the **client** `mods` folder; a copy on the dedicated server is not required for the dashboard to work.

- **Single-player:** enable cheats when creating the world, or open the world to LAN with commands enabled. Commands are processed by the integrated server.
- **Forge multiplayer server:** the player must have the operator permission level required by the command. Some commands (such as kick/ban/op) require a higher operator level than others.
- The mod does not bypass server permissions or anti-cheat rules. The server is the authority for every command.

The Command Center supports commands available to the player on the connected world/server, including commands added by other server mods. The server's command parser decides whether a command exists and whether the player is allowed to use it.

## Install the built mod

1. Install **Minecraft Java 1.21.11 Forge 61.2.4** in the Minecraft Launcher.
2. Run that Forge profile once, then close Minecraft.
3. Put `hiradadminpanel-2.1.0.jar` into `%appdata%\.minecraft\mods`.
4. Start the Forge 1.21.11 profile.
5. Join a single-player world with commands enabled or an authorized Forge server.
6. Press **P** to open the dashboard.

## Build on Windows

Requirements: **64-bit JDK 21** and internet access for the first dependency download.

1. Extract this project folder.
2. Double-click `BUILD-WINDOWS.bat`, or run `gradlew.bat build` in PowerShell/Command Prompt.
3. The compiled JAR will appear in `build\\libs\\hiradadminpanel-2.1.0.jar`.

The included Gradle bootstrap script downloads Gradle 9.3.0 into your user Gradle cache the first time it runs. ForgeGradle then downloads the Forge/Minecraft development dependencies.

## Development notes

- Forge: `1.21.11-61.2.4`
- ForgeGradle: `7.0.42` or newer within the configured `[7.0.42,8.0)` range
- Java toolchain: 21
- Mappings: official Mojang mappings for 1.21.11
- Mod ID: `hiradadminpanel`

The panel sends commands with Minecraft's normal `ClientPacketListener.sendCommand` method. It does not install a separate command executor or privileged server-side packet handler.

## Build automatically on GitHub

The repository includes `.github/workflows/build.yml`. After you push the project to GitHub, the workflow builds the mod with Java 21 and ForgeGradle dependencies, then uploads the compiled JAR as an Actions artifact.

1. Open the repository on GitHub and select **Actions**.
2. Open the latest **Build HIRAD Admin Panel** run. Wait until the build job has a green check mark.
3. At the bottom of the run summary, download **HIRAD-ADMIN-PANEL-Forge-1.21.11-61.2.4**.
4. Open the downloaded artifact ZIP and copy `hiradadminpanel-2.0.0.jar` into `%appdata%\.minecraft\mods`.

If the workflow is red, open the failed **Build mod JAR** step and read the first Java/Gradle error. A failed workflow does not produce a usable JAR.

## Upload this project to GitHub (Windows)

1. Create a new, empty repository on GitHub named `HIRAD-ADMIN-PANEL`. Do not add a README, license, or `.gitignore` on GitHub because those are already in this project.
2. Extract the project ZIP. Open the extracted `HIRAD-ADMIN-PANEL` folder in File Explorer.
3. Click the File Explorer address bar, type `cmd`, and press Enter.
4. Run these commands one at a time, replacing `YOUR-USERNAME` with your GitHub username:

```bat
git init
git add .
git commit -m "Add HIRAD Admin Panel Forge mod"
git branch -M main
git remote add origin https://github.com/YOUR-USERNAME/HIRAD-ADMIN-PANEL.git
git push -u origin main
```

Git may open a browser window so you can sign in to GitHub. After the push finishes, go to the repository's **Actions** tab to download the built JAR.


## Crash fix for Forge 61.2.4

This revision removes the `RegisterKeyMappingsEvent` subscriber that caused the `BusGroup ... requires all events ... IModBusEvent` startup failure. The panel hotkey is now detected through the client tick on the Forge event bus (P key, press edge only). The project is pinned to Forge 1.21.11-61.2.4 to match the tested runtime.


## Version 2.0.0 visual item browser

Version 2.0.0 replaces the custom item-ID entry workflow with a searchable registry-backed browser. The browser includes vanilla and installed-mod items, previews registered item icons, lets you choose All Online Players, yourself, or a player visible in the online player list, and requires confirmation before sending the give command. Destructive player commands also show a confirmation screen. The existing client-side command path remains unchanged: the connected server validates every command and permission.

The item catalog is built once per client session and cached. Search results are filtered only when the Search button is pressed, and the screen renders only the current page of item tiles to avoid rebuilding and drawing the entire registry every frame.


## Version 2.1.0 — HUD-safe interface

The dashboard and confirmation overlay now use translucent backgrounds and stop drawing above the bottom HUD-safe band. This prevents the panel's background and footer from covering the hotbar and lower HUD. The navigation sidebar and footer are contained within the dashboard frame, the connection indicator reflects the actual client connection, and item-browser rows adapt to shorter display heights. The mod does not clear or modify inventory contents simply by opening the panel; inventory-changing actions still require an explicit button press and server permission.
