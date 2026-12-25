<img src="forge122/src/main/resources/icon.png" width="128">

# Embeddium Legacy

Embeddium Legacy is a client-side performance mod for **Minecraft 1.12.2** (Forge). It is a fork of
[Celeritas](https://git.taumc.org/embeddedt/celeritas) (itself a fork of Embeddium, which came from the last free
version of Sodium) that is built for one purpose: to be the rendering foundation of **Oculus Legacy**, the 1.12.2 port of
Iris shaders, while also being a better everyday renderer than the upstream 1.12.2 build.

## How it differs from Celeritas

| | Celeritas | Embeddium Legacy |
|---|---|---|
| Targets | Many Minecraft versions and loaders; you must choose targets before anything builds | Minecraft 1.12.2 only. `./gradlew build` just works |
| Extra features (animations, particles, sky/clouds/fog, entity limits, HUD, FPS limits, search, ...) | Separate add-on, Cleanroom + Java 25 only | Built in, runs on plain Forge + Java 8 (LWJGL 2), no extra jar |
| Shader mods | No addon API; shader code has to mix into internal classes | A small supported API (`com.michaelsebero.embeddiumlegacy.api.shader`) for terrain programs, vertex format and shader state |
| Extra's renderer detection | Sniffs bytecode of the renderer to see which GUI features exist | Nothing to detect: the renderer and its features are always the same version |
| Releases | No official binaries | Versioned from `gradle.properties` (`mod_version`) |

### What "Extra built in" means here

The Celeritas Extra feature set (credit: Sumire Labs, building on Sodium Extra by FlashyReese) lives in
`forge122/src/main/java/com/michaelsebero/embeddiumlegacy/extra`. Some of it needed real porting because it assumed
Cleanroom:

* **Borderless windowed mode** is implemented on LWJGL 2's `Display` instead of Cleanroom's SDL3 window.
* **Adaptive VSync** is opt-in with `-Dembeddiumlegacy.adaptiveVsync=true`. LWJGL 2 cannot ask the driver whether
  swap-control-tear is supported, so the option is not offered by default rather than guessed.
* **IME composition drawing** in the options search box (an SDL feature) is not available.
* **Modern Clouds** still needs the optional [AssetMover](https://www.curseforge.com/minecraft/mc-mods/assetmover) mod.

### Shader mod API

```java
ShaderModApi.registerPipeline(...);      // is a pack active / is this the shadow pass / open the pack screen
ShaderModApi.registerTerrainPrograms(...); // replace the terrain program for a render pass
ShaderModApi.registerVertexTypes(...);     // supply an extended chunk vertex format
```

If a shader mod only implements the Iris API (`net.irisshaders.iris.api.v0.IrisApi`), Embeddium Legacy keeps working
with it unchanged. The API is young; expect it to grow as Oculus Legacy exercises it.

### Client chunk API

`com.michaelsebero.embeddiumlegacy.api.world.ClientChunkApi` is for mods that show chunks the server never sent, such as
[Bobby Legacy](https://github.com/Michael-Sebero/Bobby-Legacy). Embeddium Legacy only builds terrain for chunk
positions reported to it, and its visibility search cannot pass a position that has no render sections, so such a mod
reports every position it covers (`onChunkAdded`/`onChunkRemoved`) and lists its extra chunks so their entities are
drawn (`registerExtraChunks`). Reporting when a position settles, with a chunk or without one (`onChunkSettled`,
`isChunkMissing`), gets each chunk built once, when its last neighbour is there, and closes the edges beside gaps.
`rebuildChunk` builds one chunk again after it or a neighbour was replaced. `isSectionEnclosed` lets it
name sections with nothing to draw, such as solid rock underground, which are then skipped.

The default render distance is 12. Bobby Legacy brings its own (33); when it is removed, the value it left in
`options.txt` goes back to 12.

## Building

```bash
JAVA_HOME=/path/to/jdk-21-or-newer ./gradlew build
JAVA_HOME=/path/to/jdk-21-or-newer ./gradlew :forge122:runClient
```

`build/libs` ends up with exactly two jars: `embeddium-legacy-mc1.12.2-<version>.jar`, the one to install, and
`embeddium-legacy-mc1.12.2-<version>-dev.jar`, which keeps development names for use inside a dev workspace (another
mod compiles and runs against it). Intermediate jars go to `forge122/build/intermediates` and are not meant to be used.

Gradle needs a modern JDK to run; the mod itself is compiled to Java 8 bytecode (Jabel + JVMDowngrader) and runs on
Java 8.

## Staying in sync with upstream

`:common` and the `org.taumc.celeritas` / `org.embeddedt.embeddium` packages are intentionally left as upstream has
them, so fixes can be merged with `git fetch upstream && git merge upstream/stonecutter`. Embeddium Legacy's own code
lives under `com.michaelsebero.embeddiumlegacy`. Upstream's other platform trees were removed, so expect "deleted by us"
conflicts that you resolve by keeping them deleted.

## License

LGPL-3.0, like everything it is derived from. It contains code from Celeritas, Embeddium, Sodium 0.5.11 and earlier,
Celeritas Extra, Sodium Extra, and Reese's Sodium Options (MIT, see `META-INF/licenses`). It does **not** and must not
contain any code from Sodium 0.6+ or 0.5.12+, which are not available under a free license.

## Credits

* embeddedt, for Celeritas and Embeddium; the CaffeineMC team, for Sodium 0.5.11 and older; Asek3, for Rubidium
* Sumire Labs and Pepelys, for Celeritas Extra; FlashyReese, for Sodium Extra and Reese's Sodium Options; dima_dencep,
  for Embeddium Extra; Txni, anviaan, FxMorin, 1foxy2 and the GTNH team for ideas carried through Extra
* See [Celeritas's credits](https://git.taumc.org/embeddedt/celeritas) for the people behind the rendering core
