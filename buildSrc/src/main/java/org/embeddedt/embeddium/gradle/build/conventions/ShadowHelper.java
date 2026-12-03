package org.embeddedt.embeddium.gradle.build.conventions;

import com.github.jengelman.gradle.plugins.shadow.tasks.ShadowJar;
import org.gradle.api.Project;
import org.gradle.jvm.tasks.Jar;

import java.util.List;

public class ShadowHelper {
    public static void createShadowRemapJar(Project project) {
        createShadowRemapJar(project, "remapJar");
    }

    public static void createShadowRemapJar(Project project, String remapJarTaskName) {
        project.getTasks().named("shadowJar").configure(task -> {
            if (task instanceof ShadowJar shadowJar) {
                shadowJar.getConfigurations().set(List.of());
            }
        });
        project.getTasks().register("shadowRemapJar", ShadowJar.class).configure(shadowJar -> {
            shadowJar.getArchiveClassifier().set("");
            shadowJar.getConfigurations().set(List.of(project.getConfigurations().getByName("shadow")));
            shadowJar.from(project.zipTree(((Jar)project.getTasks().named(remapJarTaskName).get()).getArchiveFile()));
            shadowJar.getManifest().inheritFrom(((Jar)project.getTasks().getByName("jar")).getManifest());
            // Embeddium Legacy deliberately does NOT relocate JOML (upstream moves it to ...impl.shadow.joml).
            // Terrain shader interfaces take JOML matrices, so a relocated copy would make it impossible for another
            // mod (Oculus Legacy, built against ordinary org.joml) to implement or call them.
            shadowJar.exclude("module-info.class", "META-INF/versions/*/module-info.class");
            shadowJar.mergeServiceFiles();

            shadowJar.from("COPYING", "COPYING.LESSER", "README.md");
        });
    }
}
