# Building the ten beta ports

Use Python 3.10 or later and JDK 25. Set `JAVA_HOME` to the JDK or put both `java` and `javac` on your path. Run these commands from the repository root.

```sh
python ports/build.py --fetch
python ports/build.py 1.8.9 26.4.1
```

The first command downloads the pinned build dependencies for the whole matrix and builds all ten targets. The second shows how to rebuild selected targets offline. You need internet access only to fill the cache. Use the game files in accordance with the Minecraft EULA. Build output goes in `build/ports/dist/`. Only distribute the BindWheel JARs in that directory. The private cache contains game binaries.

## How it works

- `dependencies.json` pins each input URL and its SHA-256 digest. The builder checks downloaded and cached files before use.
- `tools/CompileApi.java` reads each legacy client's public and inherited signatures with ASM. The compile-only class files use the matching Forge SRG or Fabric intermediary mappings. Game bytecode and resources stay out of distributed JARs.
- `common/` contains the Java 8 compatible model, settings, editor and renderer. It uses the original project's assets and four translation catalogs. Saved shortcuts stay in `config/bindwheel.json`.
- `forge/` handles the two LWJGL 2 clients. `intermediary/` handles the four Fabric 1.x clients. `fabric26/` handles the newer unobfuscated APIs, including the SDL keyboard and mouse changes in 26.3. The builder resolves version-specific branches in `.java.in` before compilation.
- The game-independent wheel tests run before the matrix. Each target also runs `tests/PanelTest.java` with its corresponding Gson library. The builder checks Java class versions, archive integrity and the output allowlist.

## In-game test checklist

Use an isolated client profile with the appropriate loader. Join a local test world and bind a harmless supported command. Check that release cancels even with a slot highlighted, that a single click sends one command, and that a subwheel stays open until a second click or release. Check saving and cancelling edits, changing language, remapping the hotkey, switching focus and reopening the client. Verify rendering at two GUI scales. Please include the game version, loader and steps when reporting a problem.

The existing 1.21.10 release uses the root Gradle project and its separate YACL settings screen.
