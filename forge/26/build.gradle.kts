import me.modmuss50.mpp.ReleaseType
import me.modmuss50.mpp.platforms.modrinth.ModrinthEnvironment

plugins {
  id("tabtps.platform.shadow")
  id("net.minecraftforge.gradle")
}

val minecraftVersion = projectDir.name
val forgeBuild = mapOf(
  "26.1.2" to "64.1.7",
  "26.2" to "65.1.9",
  "26.3" to "66.1.12",
  "26.4" to "67.0.6",
).getValue(minecraftVersion)
val oldestMinecraftVersion = mapOf("26.1.2" to "26.1").getOrDefault(minecraftVersion, minecraftVersion)
val supportedMinecraftVersions = mapOf("26.1.2" to listOf("26.1", "26.1.1", "26.1.2")).getOrDefault(minecraftVersion, listOf(minecraftVersion))
val oldestForgeMajor = mapOf("26.1.2" to "62").getOrDefault(minecraftVersion, forgeBuild.substringBefore('.'))
val packFormat = mapOf(
  "26.1.2" to "101",
  "26.2" to "107",
  "26.3" to "121",
  "26.4" to "129",
).getValue(minecraftVersion)
val nextMinecraftVersion = mapOf(
  "26.1.2" to "26.2",
  "26.2" to "26.3",
  "26.3" to "26.4",
  "26.4" to "26.5",
).getValue(minecraftVersion)

val commandSources = if (minecraftVersion == "26.4") "26.4" else "legacy"
sourceSets.main {
  java.setSrcDirs(listOf(rootProject.file("mod/src/main/java"), rootProject.file("mod/src/$commandSources/java"), rootProject.file("forge/26/src/main/java")))
  resources.setSrcDirs(listOf(rootProject.file("forge/26/src/main/resources")))
}

indra {
  javaVersions {
    target(25)
    minimumToolchain(25)
  }
}

val shade: Configuration = configurations.create("shade")

configurations.implementation {
  extendsFrom(shade)
}

minecraft {
  runs {
    register("server") {
      args("--nogui")
    }
    register("client")
  }
}

dependencies {
  implementation(minecraft.dependency("net.minecraftforge:forge:$minecraftVersion-$forgeBuild"))
  shade(projects.tabtpsCommon)
  shade(libs.cloudBrigadier)
  shade(libs.adventureTextSerializerGson)
}

tasks {
  jar {
    archiveClassifier.set("unshaded")
  }

  shadowJar {
    configurations = listOf(shade)
    dependencies {
      exclude(dependency("com.google.code.gson:.*"))
      exclude(dependency("com.google.guava:.*"))
      exclude(dependency("com.google.errorprone:.*"))
      exclude(dependency("com.mojang:.*"))
      exclude(dependency("org.slf4j:.*"))
    }
    archiveFileName.set("tabtps-forge-mc$minecraftVersion-${project.version}.jar")
    exclude("module-info.class", "META-INF/versions/*/module-info.class")
    sequenceOf(
      "org.incendo.cloud",
      "io.leangen.geantyref",
      "net.kyori",
      "org.spongepowered.configurate",
      "org.checkerframework",
      "org.immutables",
    ).forEach { pkg ->
      relocate(pkg, "${rootProject.group}.${rootProject.name.lowercase()}.lib.$pkg")
    }
  }

  processResources {
    val replacements = mapOf(
      "version" to version.toString(),
      "description" to project.description,
      "minecraftVersion" to oldestMinecraftVersion,
      "nextMinecraftVersion" to nextMinecraftVersion,
      "forgeMajor" to oldestForgeMajor,
      "packFormat" to packFormat,
    )
    inputs.properties(replacements)
    filesMatching(listOf("META-INF/mods.toml", "pack.mcmeta")) {
      expand(replacements)
    }
    from(rootProject.file("assets/logo-128.png")) {
      rename { "tabtps.png" }
    }
  }
}

tabTPSPlatform {
  productionJar.set(tasks.shadowJar.flatMap { it.archiveFile })
}

publishMods.displayName.set("TabTPS Enhanced ${project.version} (Forge $minecraftVersion)")
publishMods.version.set("${project.version}+forge-$minecraftVersion")

publishMods.modrinth {
  environment = ModrinthEnvironment.SERVER_ONLY
  minecraftVersions.addAll(supportedMinecraftVersions)
  modLoaders.add("forge")
}

providers.gradleProperty("curseforgeProjectId").filter { it.isNotBlank() }.orNull?.let { curseforgeProject ->
  publishMods.curseforge {
    projectId.set(curseforgeProject)
    accessToken.set(providers.environmentVariable("CURSEFORGE_TOKEN"))
    type.set(ReleaseType.STABLE)
    file.set(tabTPSPlatform.productionJar)
    changelog.set(releaseNotes)
    minecraftVersions.addAll(supportedMinecraftVersions)
    modLoaders.add("forge")
    javaVersions.add(JavaVersion.VERSION_25)
    clientRequired.set(false)
    serverRequired.set(true)
  }
}
