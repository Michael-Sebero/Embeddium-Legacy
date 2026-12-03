// Embeddium Legacy: a single-target (Minecraft 1.12.2) fork of Celeritas.
//
// `./gradlew build` builds the mod. The release jar and the -dev jar end up in build/libs.

val modVersion: String = providers.gradleProperty("mod_version").get()

allprojects {
    group = "com.michaelsebero.embeddiumlegacy"
    version = modVersion
}
