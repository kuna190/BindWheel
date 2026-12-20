# BindWheel

**Minecraft Java · Fabric and Forge · Client-side · [MIT](LICENSE)**

Hold **Left Alt** to see your commands. Click a slot to run one command or open a subwheel in the same spot. Release the key to cancel, even when a slot is highlighted.

[Choose your Minecraft version](#install) · [What's new](CHANGELOG.md)

![A highlighted Gear slot on the main wheel and its eight shortcuts on the second wheel](docs/preview.png)

*Example layout rendered with the mod's wheel renderer. The backdrop and font are illustrative. The Gear group is an example you can create in the editor.*

## Install

Choose **one** JAR for your exact game version. Put it and the listed dependencies in the client’s `mods` folder. The server needs no BindWheel installation.

| Minecraft Java | Loader | Java | Extra mods | Download |
| --- | --- | --- | --- | --- |
| 26.4.1 | Fabric | 25 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc26.4.1.jar?raw=true) |
| 26.3 | Fabric | 25 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc26.3.jar?raw=true) |
| 26.2 | Fabric | 25 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc26.2.jar?raw=true) |
| 26.1.2 | Fabric | 25 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc26.1.2.jar?raw=true) |
| 1.21.11 | Fabric | 21 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc1.21.11.jar?raw=true) |
| 1.21.10 | Fabric | 21 | Fabric API + YACL 3.8.2+ | [1.2.0 release](downloads/BindWheel-1.2.0-mc1.21.10.jar?raw=true) |
| 1.21.4 | Fabric | 21 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc1.21.4.jar?raw=true) |
| 1.21.1 | Fabric | 21 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc1.21.1.jar?raw=true) |
| 1.20.1 | Fabric | 17 | Fabric API | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-fabric-mc1.20.1.jar?raw=true) |
| 1.12.2 | Forge | 8 | None | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-forge-mc1.12.2.jar?raw=true) |
| 1.8.9 | Forge | 8 | None | [1.3.0 beta 1](downloads/BindWheel-1.3.0-beta.1-forge-mc1.8.9.jar?raw=true) |

Install [Forge](https://files.minecraftforge.net/) or [Fabric Loader](https://fabricmc.net/use/installer/) for the selected row. Fabric builds require [Fabric API](https://modrinth.com/mod/fabric-api). The 1.21.10 release also requires [YACL](https://modrinth.com/mod/yacl) and supports [Mod Menu](https://modrinth.com/mod/modmenu).

The ten beta builds have a built-in editor. Automated tests cover the wheel, editor and saved settings. In-game verification is pending. On 1.8.9, commands are limited to 100 characters including the slash. Longer commands are blocked.

Keep `config/bindwheel.json` when upgrading. Remove the older BindWheel or KoloBindow JAR before installing a new one. [SHA-256 checksums](downloads/SHA256SUMS.txt) are available for every download.

## Controls

| Input | Action |
| --- | --- |
| Hold Left Alt | Open the main wheel |
| Release the key | Close either wheel without running a command |
| Left-click a command | Send it once and close |
| Left-click a subwheel | Open its eight slots in place |
| Left-click the center of a subwheel | Return to the main wheel |
| Right-click any slot | Edit its name, icon and action |
| Right-click the center | Open settings and a live preview |

Change the opening key in **Options → Controls → Key Binds → BindWheel**. Choose a key that leaves both mouse buttons available.

## Build your own wheel

Right-click a slot and choose **Command**. Try `/spawn` if your server supports it. You can omit the leading slash. To clear a command, empty both fields and save.

For a group such as **Gear**, choose **Subwheel** instead. Give it a name and an icon, then click a numbered slot to add a command. Click **Done** for each shortcut and **Save** for the whole subwheel. A main slot can switch back to a single command and keep its subwheel for later. The eight main slots can hold up to **64 commands** across two levels.

Commands run with your usual permissions. Replace the examples with commands available on your server and follow its rules. Settings are stored locally in plain text and shared across the servers you visit with this instance. Avoid storing secrets in shortcuts.

## Language and appearance

Right-click the center. In the beta builds, click the language button to cycle through languages and save. Use **RGB** for colors, **%** for transparency and size, and **Aa** for display options. On 1.21.10, use Appearance → Language or open the settings through Mod Menu.

| Language | Menu path |
| --- | --- |
| English | Appearance → Language |
| Polski | Wygląd → Język |
| Español | Aspecto → Idioma |
| Deutsch | Aussehen → Sprache |

**Auto** follows your game's language, including regional variants, with English as the fallback. Custom names and commands stay as entered. Minecraft's key binding list and standard YACL buttons follow the game's language.

Choose from **20 icons**, including a pet, armor set, potion and pouch. Adjust the colors of the ring, center, text, icons and highlight, or try the violet and gold preset. Adjust transparency and background dimming. Scale the wheel from 60% to 140%. Hide the command preview while streaming. Resetting the appearance keeps your language and shortcuts.

## Build from source

For the ten beta versions, follow the [multi-version build guide](ports/README.md).

### Minecraft 1.21.10

Use a JDK 21 environment. The project includes a Gradle build for Fabric Loom and an offline Windows build for a matching Prism Launcher installation.

### Gradle

With a compatible Gradle installation on your path, run `gradle build` from the repository root. The build downloads the dependencies, runs `wheelTest` and places the remapped JAR in `build/libs/`.

### Windows with Prism Launcher

`Build.bat` reads the standard Prism Launcher folder under `%APPDATA%`. Start a Fabric 1.21.10 instance once so the remapped client and libraries are available. This build requires Fabric API, YACL and Mod Menu at compile time. The tested versions are Loader 0.19.3, Fabric API 0.138.4+1.21.10, YACL 3.8.2 and Mod Menu 16.0.1.

Run `Build.bat` and enter the instance folder name, or use `Build.bat "My Instance"`. This runs the checks and creates `build/BindWheel-1.2.0-mc1.21.10.jar`. The offline mapping list is specific to this source version. Use Loom when adding calls to Minecraft's API.

## Contributing

Use the [English catalog](src/main/resources/assets/bindwheel/lang/en_us.json) as a reference for translations. Keep their keys in sync. Tests cover selection, release cancellation, duplicate clicks, subwheel navigation, configuration upgrades and language changes.

When reporting a problem, include your game, loader and dependency versions and the steps to reproduce it. Remove personal commands and server details from any screenshots or logs.

Released under the [MIT License](LICENSE).
