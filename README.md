# BindWheel

**Minecraft Java 1.21.10 · Fabric · Client-side · [MIT](LICENSE)**

Hold **Left Alt** to see your commands. Click a slot to run one command or open a subwheel in the same spot. Release the key to cancel, even when a slot is highlighted.

[Download BindWheel 1.2.0](downloads/BindWheel-1.2.0-mc1.21.10.jar?raw=true) · [What's new](CHANGELOG.md)

![A highlighted Gear slot on the main wheel and its eight shortcuts on the second wheel](docs/preview.png)

*Example layout rendered with the mod's wheel renderer. The backdrop and font are illustrative. The Gear group is an example you can create in the editor.*

## Install

Use **Minecraft Java 1.21.10** with **Java 21**. Install BindWheel on the client. The server needs no BindWheel installation.

- [Fabric Loader](https://fabricmc.net/use/installer/) 0.17.2 or newer for Minecraft Java 1.21.10
- [Fabric API](https://modrinth.com/mod/fabric-api) for 1.21.10
- [YetAnotherConfigLib (YACL)](https://modrinth.com/mod/yacl) 3.8.2 or newer for Fabric 1.21.10
- [Mod Menu](https://modrinth.com/mod/modmenu) is optional. It adds another way to open the settings.

Place the mod JAR, Fabric API and YACL in your instance's `mods` folder. If you're upgrading from KoloBindow, remove the old JAR and keep `config/bindwheel.json`. Both versions use the mod ID `bindwheel`.

<details>
<summary>Verify the download</summary>

SHA-256 for `BindWheel-1.2.0-mc1.21.10.jar`

```text
fd1c8ba25cbf0de9367a0070e4eb477c70c332a8dacf2daa7d0667cf2d02248a
```

</details>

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

Right-click the center of the wheel, select **Appearance → Language**, choose a language and save. You can also open the settings through Mod Menu.

| Language | Menu path |
| --- | --- |
| English | Appearance → Language |
| Polski | Wygląd → Język |
| Español | Aspecto → Idioma |
| Deutsch | Aussehen → Sprache |

**Auto** follows your game's language, including regional variants, with English as the fallback. Custom names and commands stay as entered. Minecraft's key binding list and standard YACL buttons follow the game's language.

Choose from **20 icons**, including a pet, armor set, potion and pouch. Adjust the colors of the ring, center, text, icons and highlight, or try the violet and gold preset. Adjust transparency and background dimming. Scale the wheel from 60% to 140%. Hide the command preview while streaming. Resetting the appearance keeps your language and shortcuts.

## Build from source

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
