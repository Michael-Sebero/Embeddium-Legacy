import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar
import com.gtnewhorizons.retrofuturagradle.mcp.JSTTransformerTask
import com.gtnewhorizons.retrofuturagradle.modutils.ModUtils
import org.embeddedt.embeddium.gradle.build.conventions.ShadowHelper
import org.embeddedt.embeddium.gradle.mdg.remapper.ReobfuscateCodeAndMixinsTask

plugins {
    id("com.gtnewhorizons.retrofuturagradle")
    id("com.gradleup.shadow")
    id("embeddium-mdg-remapper")
    id("maven-publish")
}

group = "com.michaelsebero.embeddiumlegacy"
version = rootProject.version

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(8))
    }
}

base.archivesName = "embeddium-legacy-mc1.12.2"

// Exactly two jars are meant to be picked up, both in <repo>/build/libs: the release jar and the "-dev" jar for
// development environments. Every other jar this build makes is an intermediate and goes here instead.
val releaseDir = rootProject.layout.buildDirectory.dir("libs")
val intermediateDir = layout.buildDirectory.dir("intermediates")

val modCompileOnly = configurations.create("modCompileOnly")
configurations.compileOnly.get().extendsFrom(modCompileOnly)
val modRuntimeOnly = configurations.create("modRuntimeOnly")
configurations.runtimeOnly.get().extendsFrom(modRuntimeOnly)

val celeritasLwjglVersion = "3.3.3"

minecraft {
    mcVersion.set("1.12.2")
}

repositories {
    exclusiveContent {
        forRepository { maven("https://maven.cleanroommc.com") }
        filter {
            includeGroup("zone.rong")
            // AssetMover, used only for the optional Modern Clouds texture
            includeGroup("com.cleanroommc")
        }
    }
    exclusiveContent {
        forRepository {
            maven {
                url = uri("https://cursemaven.com")
            }
        }
        filter {
            includeGroup("curse.maven")
        }
    }
    exclusiveContent {
        forRepository {
            maven {
                name = "Modrinth"
                url = uri("https://api.modrinth.com/maven")
            }
        }
        filter {
            includeGroup("maven.modrinth")
        }
    }
    exclusiveContent {
        forRepository { maven("https://nexus.gtnewhorizons.com/repository/public/") }
        filter {
            includeGroupAndSubgroups("com.gtnewhorizons")
            includeGroup("com.github.GTNewHorizons")
        }
    }
    exclusiveContent {
        forRepository { maven("https://maven.taumc.org/releases") }
        filter {
            includeGroupAndSubgroups("org.taumc")
        }
    }
    mavenCentral()
}

val forgePatchDeps = configurations.create("forgePatchDeps") {
    isCanBeResolved = true
    isCanBeConsumed = false
}

configurations {
    named("shadow") {
        attributes {
            attribute(ModUtils.DEOBFUSCATOR_TRANSFORMED, true)
        }
    }
}

// RFG swaps in arm64 LWJGL 2 and jinput natives on Apple Silicon, but not these, which only ship x86 natives in the
// versions Minecraft pins. The replacements are the ones Prism Launcher uses. Upstream java-objc-bridge 1.1 is
// universal but built for Java 11, so this is MinecraftMachina's Java 8 build of it.
if (System.getProperty("os.name").startsWith("Mac") && System.getProperty("os.arch") == "aarch64") {
    repositories {
        exclusiveContent {
            forRepository {
                ivy {
                    name = "java-objc-bridge-mmachina"
                    url = uri("https://github.com/MinecraftMachina/Java-Objective-C-Bridge/releases/download/")
                    patternLayout { artifact("[revision]/[module]-1.1.[ext]") }
                    metadataSources { artifact() }
                }
            }
            filter { includeVersion("ca.weblite", "java-objc-bridge", "1.1.0-mmachina.1") }
        }
    }

    configurations.all {
        resolutionStrategy.dependencySubstitution {
            substitute(module("net.java.dev.jna:jna")).using(module("net.java.dev.jna:jna:5.13.0"))
                .because("JNA 4.4.0 has no darwin-aarch64 native")
            substitute(module("ca.weblite:java-objc-bridge")).using(module("ca.weblite:java-objc-bridge:1.1.0-mmachina.1"))
                .because("java-objc-bridge 1.0.0 has no arm64 native")
        }
    }
}

dependencies {
    val lombokVersion = rootProject.findProperty("lombok_version").toString()
    compileOnly("org.projectlombok:lombok:${lombokVersion}")
    annotationProcessor("org.projectlombok:lombok:${lombokVersion}")

    val jabelVersion = rootProject.findProperty("jabel_version").toString()

    annotationProcessor("com.github.GTNewHorizons:jabel-javac-plugin:${jabelVersion}")
    compileOnly("com.github.GTNewHorizons:jabel-javac-plugin:${jabelVersion}")

    implementation(project(":common", configuration = "downgraded")) {
        isTransitive = false
    }
    shadow(project(":common", configuration = "downgraded")) {
        isTransitive = false
    }
    "shadow"("org.joml:joml:1.10.5")
    implementation("org.joml:joml:1.10.5")
    implementation("zone.rong:mixinbooter:10.5")
    compileOnly("com.gtnewhorizons.retrofuturabootstrap:RetroFuturaBootstrap:1.0.11") {
        exclude(group = "org.apache.logging.log4j")
    }
    "modRuntimeOnly"("curse.maven:ae2-223794:2747063")
    modCompileOnly("maven.modrinth:fluidlogged-api:3.0.6")
    modCompileOnly("com.cleanroommc:assetmover:${rootProject.findProperty("asset_mover_version")}") {
        isTransitive = false
    }
}

tasks.named<JavaCompile>("compileJava") {
    sourceCompatibility = "21"
    options.release = 8

    javaCompiler = javaToolchains.compilerFor {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

tasks.named("reobfJar").configure {
    enabled = false
}

tasks.register<ReobfuscateCodeAndMixinsTask>("celeritasRemapJar") {
    tsrgMappings = mcpTasks.srgFile("mcp-srg.srg")
    deobfMinecraftJar = mcpTasks.taskPackagePatchedMc.flatMap { it.archiveFile }
    classpath = sourceSets.main.get().compileClasspath
    archiveBaseName.set(base.archivesName)
    archiveClassifier.set("reobf")
    destinationDirectory.set(intermediateDir)
    input = tasks.named<Jar>("jar").flatMap { it.archiveFile }
    dependsOn(mcpTasks.taskGenerateForgeSrgMappings)
}

ShadowHelper.createShadowRemapJar(project, "celeritasRemapJar")

tasks.named<ShadowJar>("shadowRemapJar") {
    destinationDirectory.set(releaseDir)
}

// The Shadow plugin's stock `shadowJar` (the "-all" jar) is configured to bundle nothing here, so it produces a jar
// without :common that cannot start. The release jar is `shadowRemapJar` (remapped, with :common and JOML), so make
// that what `assemble`/`build` produce, and stop emitting the misleading one.
tasks.named("shadowJar") {
    enabled = false
}
tasks.named("assemble") {
    dependsOn("shadowRemapJar", "devJar")
}

tasks.named<JSTTransformerTask>("applyJST") {
    accessTransformerFiles.from("src/main/resources/META-INF/embeddiumlegacy_at.cfg")
}

tasks.named<Jar>("jar") {
    archiveClassifier.set("plain")
    destinationDirectory.set(intermediateDir)
    manifest {
        attributes["FMLAT"] = "embeddiumlegacy_at.cfg"
        attributes["FMLCorePlugin"] = "org.taumc.celeritas.core.CeleritasLoadingPlugin"
        attributes["FMLCorePluginContainsFMLMod"] = "true"
        attributes["ForceLoadAsMod"] = "true"
    }
}

tasks.processResources.configure {
    val modProps = mapOf(
        "mod_id" to rootProject.property("mod_id").toString(),
        "mod_name" to rootProject.property("mod_name").toString(),
        "mod_description" to rootProject.property("mod_description").toString(),
        "mod_authors" to rootProject.property("mod_authors").toString(),
        "mod_credits" to rootProject.property("mod_credits").toString(),
        "mod_url" to rootProject.property("mod_url").toString(),
        "version" to version.toString(),
    )
    inputs.properties(modProps)

    // mcmod.info and pack.mcmeta both carry ${...} placeholders; filter nothing else so shaders/lang stay untouched.
    filesMatching(listOf("mcmod.info", "pack.mcmeta")) {
        expand(modProps)
    }

    // Forge only hands a mod's own resource domain (assets/embeddiumlegacy) to the language loader when the lang file is also
    // there under the region-capitalised name (en_US.lang next to en_us.lang). Without it every key in the file stays a raw
    // key in the options screen ("rso.search_bar_empty", "celeritasextra.page.sky_clouds"...). Other domains are unaffected.
    // The capitalised copies are made here so the two spellings cannot drift apart in the source tree.
    from("src/main/resources/assets/embeddiumlegacy/lang") {
        include("*.lang")
        into("assets/embeddiumlegacy/lang")
        rename { name ->
            val match = Regex("^([a-z]{2})_([a-z]{2})\\.lang$").matchEntire(name)
            if (match != null) match.groupValues[1] + "_" + match.groupValues[2].uppercase() + ".lang" else name
        }
    }
}

// The "-dev" jar: a development-environment flavour of the mod for other mods to compile and run against (Oculus Legacy does this).
// Unlike the release jar it keeps MCP names, so it works in a RetroFuturaGradle workspace; :common and JOML are bundled
// so a dependent only needs this one artifact.
val devJar = tasks.register<ShadowJar>("devJar") {
    group = "build"
    description = "Assembles the deobfuscated jar that dependent mods compile and run against."
    archiveClassifier.set("dev")
    destinationDirectory.set(releaseDir)
    from(sourceSets.main.get().output)
    configurations.set(listOf(project.configurations.getByName("shadow")))
    manifest.inheritFrom(tasks.named<Jar>("jar").get().manifest)
    exclude("module-info.class", "META-INF/versions/*/module-info.class")
    mergeServiceFiles()
}

publishing {
    publications {
        create<MavenPublication>("default") {
            artifactId = base.archivesName.get()
            artifact(tasks.named<ShadowJar>("shadowRemapJar").map { it.archiveFile })
            artifact(devJar) {
                classifier = "dev"
            }
        }
    }
}
