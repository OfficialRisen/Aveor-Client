plugins {
    java
    id("gg.essential.loom") version "0.10.0.+"
    id("dev.architectury.architectury-pack200") version "0.1.3"
}

val baseGroup: String by project
val mcVersion: String by project
val modid: String by project
val modVersion: String by project

group = baseGroup
version = modVersion

java {
    // Run Gradle on JDK 17 and emit Java 8-compatible class files for Forge 1.8.9.
    sourceCompatibility = JavaVersion.VERSION_1_8
    targetCompatibility = JavaVersion.VERSION_1_8
}

loom {
    forge {
        pack200Provider.set(dev.architectury.pack200.java.Pack200Adapter())
        // Change "mixins.aveor.json" if your mixin JSON file has a different name
        mixinConfig("mixins.${modid}.json")
    }
    mixin {
        defaultRefmapName.set("mixins.${modid}.refmap.json")
    }
}

repositories {
    mavenCentral()
    maven("https://maven.minecraftforge.net/")
    maven("https://spongepowered.org")
}

dependencies {
    minecraft("com.mojang:minecraft:1.8.9")
    mappings("de.oceanlabs.mcp:mcp_stable:22-1.8.9")
    forge("net.minecraftforge:forge:1.8.9-11.15.1.2318-1.8.9")

    // SpongePowered Mixin 0.7.11-SNAPSHOT + Annotation Processor
    implementation("org.spongepowered:mixin:0.7.11-SNAPSHOT") {
        isTransitive = false
    }
    annotationProcessor("org.spongepowered:mixin:0.7.11-SNAPSHOT")
}

tasks.withType<JavaCompile> {
    options.encoding = "UTF-8"
}

tasks.jar {
    archiveBaseName.set(modid)
    manifest.attributes(
        "FMLCorePluginContainsFMLMod" to "true",
        "MixinConfigs" to "mixins.${modid}.json",
        "TweakClass" to "org.spongepowered.asm.launch.MixinTweaker",
        "TweakOrder" to "0",
        "ForceLoadAsMod" to "true"
    )
}

tasks.processResources {
    inputs.property("version", project.version)
    inputs.property("mcversion", mcVersion)
    filesMatching("mcmod.info") {
        expand("version" to project.version, "mcversion" to mcVersion)
    }
}

tasks.assemble {
    dependsOn(tasks.named("remapJar"))
}
