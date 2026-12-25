# Embeddium Legacy

A single-target (Minecraft 1.12.2 / Forge) fork of Celeritas, with Celeritas Extra built in and a shader-mod API for
Oculus Legacy. See `README.md` for what differs from upstream.

## Layout

- `common/`: Minecraft-agnostic rendering core, `org.embeddedt.embeddium.impl.*` and `org.taumc.celeritas.api`. Groovy
  build script. Must stay compatible with fastutil 7.1.0. Also holds the shader-mod API,
  `com.michaelsebero.embeddiumlegacy.api.shader`.
- `forge122/`: the platform layer (RetroFuturaGradle). Celeritas code in `org.taumc.celeritas.*`; the Extra features in
  `com.michaelsebero.embeddiumlegacy.extra.*`.
- `plugins/celeritas-mdg-plugin`: build-time reobfuscation plugin (tiny-remapper). Leave it alone unless the build breaks.
- No Stonecutter, no `modern/`, no other loaders. The repo root has no `src/`; use module-prefixed paths.

## Conventions that exist for a reason

- **Do not rename upstream packages or move upstream files.** `org.embeddedt.embeddium.*` and `org.taumc.celeritas.*`
  stay as upstream has them so `git merge upstream/...` stays tractable. New code goes under
  `com.michaelsebero.embeddiumlegacy`. Prefer small, clearly-marked edits to upstream files.
- The Forge mod id is `embeddiumlegacy` (`CeleritasVintage.MODID`). The option API's namespace is still `"celeritas"`
  (hard-coded in `:common`); never pass it to Forge's mod list, use `PlatformUtil.getModContainer`/`canonicalModId`.
- **Java 8 bytecode.** `forge122` compiles with `release = 8` through Jabel. Records need `@Desugar`
  (`com.github.bsideup.jabel.Desugar`). Post-8 library calls (`List.of`, `Stream.toList`, `Math.clamp`, `Set.of`,
  `readAllBytes`, `Buffer` covariant returns, ...) do not exist there; use `extra/util/Jdk` or plain Java 8. `:common`
  is JVMDowngrader'd and may use newer APIs.
- **LWJGL 2 API only** in `forge122`: use what vanilla 1.12.2 uses (`Display`, `GLContext`, `BufferUtils`). Never
  `org.lwjgl.system`, `org.lwjgl.opengl.GL`, SDL or `com.cleanroommc.*` classes: they do not exist on Forge.
- The Extra mixins that patch Celeritas's own GUI classes (`extra/mixin/options_search`) are mixins on purpose, to avoid
  conflicts with upstream's GUI refactoring. Everything else of Extra's is plain code.

## Building and verifying

- `JAVA_HOME` must be a modern JDK (the default `java` on this machine is 8): `JAVA_HOME=/usr/lib/jvm/java-25-openjdk`.
- `./gradlew :forge122:compileJava`, `build` (release jar and `-dev` jar in `build/libs`), `:forge122:runClient`.
- Compiling proves symbols only. Mixin targets are strings and fail at runtime, so after touching mixins run the client
  with `JAVA_TOOL_OPTIONS="-Dmixin.debug.export=true -Dmixin.debug.verify=true"` and check `forge122/run/.mixin.out`.
- Builds are slow and memory-hungry; run one Gradle build at a time.
- Never run anything that publishes artifacts.

## Licensing

- Never read, port or cherry-pick Sodium 0.6+ code, or commits that came from that lineage. Its license is
  incompatible. Do not pull upstream Iris changes that clearly depend on or derive from newer Sodium either.
- Keep the copyright headers on files that came from Celeritas Extra (Pepelys / Sumire Labs, LGPL-3.0-only).

Use Serena for code navigation and edits. At session start, call initial_instructions, then activate the project at /home/user/Files/GitHub/Embeddium-Legacy.
Prefer find_symbol, get_symbols_overview and find_referencing_symbols over reading whole files. Read full files only when symbol lookup isn't enough.
