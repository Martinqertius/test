# Bot Tier Tagger (Fabric client mod)

A client-side Minecraft mod that displays the tiers from Martinqertius's Bot Tiers website before players' normal name tags.

## Target version

- Minecraft Java Edition **1.21.11**
- Fabric Loader
- Fabric API
- Java 21

The mod only needs to be installed in your own `mods` folder. Server owners do not need to install it. Other players will not see the tags unless they also install the mod.

## How it works

The mod downloads the public JSON file from:

`https://martinqertius.github.io/Bot-tiers/data.json`

It reads the `P` player array, matches Minecraft usernames without case sensitivity, and reads the selected gamemode from each player's `t` object. The list is refreshed every five minutes.

## In-game commands

- `/bottier mode Overall` — select the displayed gamemode.
- `/bottier mode SMP` — example for SMP.
- `/bottier mode Cpvp` — example for Crystal PvP.
- `/bottier reload` — download the latest list now.
- `/bottier hide` — hide tier tags.
- `/bottier show` — show tier tags.
- `/bottier status` — show selected mode, player count, and last download status.

Available modes: `Overall`, `Cpvp`, `Axe`, `Sword`, `UHC`, `Npot`, `Pot`, `SMP`, `Mace`.

Settings are saved in `.minecraft/config/bot-tier-tagger.properties`.

## Build the JAR

**Easiest route (GitHub Actions):**

1. Create a separate, empty GitHub repository for the mod. Keep your Bot Tiers website repository as it is.
2. Extract this ZIP and upload the contents of the `BotTierTagger` folder to the new repository. Make sure `.github/workflows/build.yml` is included.
3. Open the repository's **Actions** tab and allow GitHub Actions if prompted. The workflow should build automatically after the upload.
4. Open the completed **Build Bot Tier Tagger** run and download the `bot-tier-tagger` artifact.
5. The artifact contains the mod JAR. Put the JAR, plus Fabric API, into your Minecraft 1.21.11 `mods` folder.

**Build locally:** install a **Java 21 JDK** and **Gradle 9.2.1 or newer**, then run `gradle build` from this folder. The remapped JAR will be in `build/libs/`.

This source project is pinned to Fabric API `0.141.7+1.21.11`, Fabric Loader `0.18.2`, Yarn `1.21.11+build.4`, and Fabric Loom `1.14.9`.

## Current limitations

- Tier tags are local to the player using the mod. They are not sent to the server or to other players.
- Player names must match the Minecraft usernames in Bot Tiers. Servers that replace names with nicknames may not match the list.
- This version adds the tier to the normal player name tag. A server that suppresses name tags entirely may also suppress the tier display.
- The first version does not draw tags through walls or reveal hidden/vanished players.
